package com.erpscm.dto.common;

public record ItemDto(Long id, String itemCode, String description, Long categoryId, Long uomId, String uomCode) {
}
