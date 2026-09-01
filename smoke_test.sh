#!/bin/bash
set -e
BASE=http://localhost:8090

echo "=================================================================="
echo "ERP SCM SMOKE TEST"
echo "=================================================================="

login() {
  curl -s -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"Password123!\"}" | python3 -c "import sys,json;print(json.load(sys.stdin)['accessToken'])" 2>/dev/null || \
  curl -s -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$1\",\"password\":\"Password123!\"}" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4
}

echo
echo "--- 1. Login as rrequester, mmanager, wclerk ---"
RREQ=$(login rrequester)
MGR=$(login mmanager)
CLERK=$(login wclerk)
echo "rrequester token: ${RREQ:0:24}..."
echo "mmanager token:    ${MGR:0:24}..."
echo "wclerk token:      ${CLERK:0:24}..."

echo
echo "--- 2. Look up master data (item, warehouse, supplier) ---"
ITEM_ID=$(curl -s "$BASE/api/master-data/items" -H "Authorization: Bearer $RREQ" | grep -o '"id":[0-9]*,"itemCode":"ITEM-LAPTOP"' | grep -o '^"id":[0-9]*' | grep -o '[0-9]*')
UOM_CODE_LOOKUP=$(curl -s "$BASE/api/master-data/items" -H "Authorization: Bearer $RREQ")
echo "items: $UOM_CODE_LOOKUP"
WAREHOUSE_ID=$(curl -s "$BASE/api/master-data/warehouses" -H "Authorization: Bearer $RREQ" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
SUPPLIER_ID=$(curl -s "$BASE/api/master-data/suppliers" -H "Authorization: Bearer $RREQ" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
SUB_ID=$(curl -s "$BASE/api/master-data/subinventories" -H "Authorization: Bearer $RREQ" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
LOC_ID=$(curl -s "$BASE/api/master-data/locators" -H "Authorization: Bearer $RREQ" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
echo "warehouse=$WAREHOUSE_ID supplier=$SUPPLIER_ID subinventory=$SUB_ID locator=$LOC_ID"

echo
echo "--- 3. rrequester creates a PR (item=$ITEM_ID, qty=3, price=500 => total 1500) ---"
UOM_ID=$(echo "$UOM_CODE_LOOKUP" | grep -o '"uomId":[0-9]*' | head -1 | grep -o '[0-9]*')
PR_JSON=$(curl -s -X POST "$BASE/api/purchase-requisitions" -H "Authorization: Bearer $RREQ" -H "Content-Type: application/json" \
  -d "{\"justification\":\"smoke test laptops\",\"lines\":[{\"itemId\":$ITEM_ID,\"quantity\":3,\"uomId\":$UOM_ID,\"unitPrice\":500}]}")
echo "$PR_JSON"
PR_ID=$(echo "$PR_JSON" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
echo "Created PR id=$PR_ID"

echo
echo "--- 4. rrequester submits PR for approval ---"
curl -s -X POST "$BASE/api/purchase-requisitions/$PR_ID/submit" -H "Authorization: Bearer $RREQ"
echo

echo
echo "--- 5. mmanager approves PR ---"
curl -s -X POST "$BASE/api/purchase-requisitions/$PR_ID/approve" -H "Authorization: Bearer $MGR"
echo

echo
echo "--- 6. mmanager converts approved PR into a PO ---"
PO_JSON=$(curl -s -X POST "$BASE/api/purchase-orders" -H "Authorization: Bearer $MGR" -H "Content-Type: application/json" \
  -d "{\"sourcePrId\":$PR_ID,\"supplierId\":$SUPPLIER_ID,\"warehouseId\":$WAREHOUSE_ID}")
echo "$PO_JSON"
PO_ID=$(echo "$PO_JSON" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
PO_LINE_ID=$(echo "$PO_JSON" | grep -o '"lines":\[{"id":[0-9]*' | grep -o '[0-9]*$')
echo "Created PO id=$PO_ID, line id=$PO_LINE_ID"

echo
echo "--- 7. wclerk posts a PARTIAL receipt (2 of 3) ---"
curl -s -X POST "$BASE/api/receipts" -H "Authorization: Bearer $CLERK" -H "Content-Type: application/json" \
  -d "{\"purchaseOrderId\":$PO_ID,\"lines\":[{\"poLineId\":$PO_LINE_ID,\"quantityReceived\":2,\"subinventoryId\":$SUB_ID,\"locatorId\":$LOC_ID}]}"
echo

echo
echo "--- 8. Check on-hand quantity after partial receipt (expect 2) ---"
curl -s "$BASE/api/reports/onhand" -H "Authorization: Bearer $CLERK"
echo

echo
echo "--- 9. wclerk posts the FINAL receipt (remaining 1 of 3) ---"
curl -s -X POST "$BASE/api/receipts" -H "Authorization: Bearer $CLERK" -H "Content-Type: application/json" \
  -d "{\"purchaseOrderId\":$PO_ID,\"lines\":[{\"poLineId\":$PO_LINE_ID,\"quantityReceived\":1,\"subinventoryId\":$SUB_ID,\"locatorId\":$LOC_ID}]}"
echo

echo
echo "--- 10. Check PO status is now CLOSED and on-hand is 3 ---"
curl -s "$BASE/api/purchase-orders/$PO_ID" -H "Authorization: Bearer $CLERK"
echo
curl -s "$BASE/api/reports/onhand" -H "Authorization: Bearer $CLERK"
echo

echo
echo "--- 11. Attempt to OVER-RECEIVE (PO line is fully received - expect 409 rejection) ---"
curl -s -w "\nHTTP:%{http_code}\n" -X POST "$BASE/api/receipts" -H "Authorization: Bearer $CLERK" -H "Content-Type: application/json" \
  -d "{\"purchaseOrderId\":$PO_ID,\"lines\":[{\"poLineId\":$PO_LINE_ID,\"quantityReceived\":1,\"subinventoryId\":$SUB_ID,\"locatorId\":$LOC_ID}]}"

echo
echo "--- 12. RBAC denial: rrequester (no PR_APPROVE) attempts to approve a PR ---"
PR2_JSON=$(curl -s -X POST "$BASE/api/purchase-requisitions" -H "Authorization: Bearer $RREQ" -H "Content-Type: application/json" \
  -d "{\"justification\":\"second smoke test PR\",\"lines\":[{\"itemId\":$ITEM_ID,\"quantity\":1,\"uomId\":$UOM_ID,\"unitPrice\":10}]}")
PR2_ID=$(echo "$PR2_JSON" | grep -o '"id":[0-9]*' | head -1 | grep -o '[0-9]*')
curl -s -X POST "$BASE/api/purchase-requisitions/$PR2_ID/submit" -H "Authorization: Bearer $RREQ" > /dev/null
curl -s -w "\nHTTP:%{http_code}\n" -X POST "$BASE/api/purchase-requisitions/$PR2_ID/approve" -H "Authorization: Bearer $RREQ"

echo
echo "=================================================================="
echo "SMOKE TEST COMPLETE"
echo "=================================================================="
