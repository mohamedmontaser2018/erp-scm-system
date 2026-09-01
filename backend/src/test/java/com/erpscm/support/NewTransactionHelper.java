package com.erpscm.support;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Runs work in a brand-new, independent transaction (REQUIRES_NEW) that
 * commits on its own — used to simulate "two different managers, two
 * different sessions" editing the same row, which a single @Transactional
 * test method (one shared persistence context) cannot realistically model.
 */
@Component
public class NewTransactionHelper {

    @Autowired
    private EntityManager entityManager;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public <T> T call(Supplier<T> work) {
        return work.get();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void run(Runnable work) {
        work.run();
    }

    public <T> T detach(Function<EntityManager, T> loader) {
        T result = loader.apply(entityManager);
        entityManager.detach(result);
        return result;
    }
}
