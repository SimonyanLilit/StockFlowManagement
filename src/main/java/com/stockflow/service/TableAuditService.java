package com.stockflow.service;

import com.stockflow.dto.response.UserRevisionResponse;
import com.stockflow.entity.User;
import jakarta.persistence.EntityManager;

import java.util.List;

import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates table audit business operations and transactional rules.
 */
@Service
public class TableAuditService {
    private final EntityManager entityManager;

    public TableAuditService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Returns recent audited user revisions.
     *
     * @param limit maximum number of records to return
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<UserRevisionResponse> userRevisions(int limit) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        @SuppressWarnings("unchecked")
        List<Object[]> rows =
                reader
                        .createQuery()
                        .forRevisionsOfEntity(User.class, false, true)
                        .addOrder(AuditEntity.revisionNumber().desc())
                        .setMaxResults(Math.min(Math.max(limit, 1), 200))
                        .getResultList();
        return rows.stream()
                .map(
                        row -> {
                            User user = (User) row[0];
                            Number actualRevision = (Number) getRevisionId(row[1]);
                            RevisionType type = (RevisionType) row[2];
                            return new UserRevisionResponse(
                                    actualRevision,
                                    reader.getRevisionDate(actualRevision).toInstant(),
                                    type.name(),
                                    user.getId(),
                                    user.getFirstName(),
                                    user.getLastName(),
                                    user.getEmail(),
                                    user.isEnabled(),
                                    user.getRoles().stream().map(role -> role.getName().name()).sorted().toList());
                        })
                .toList();
    }

    private Object getRevisionId(Object revisionEntity) {
        try {
            return revisionEntity.getClass().getMethod("getId").invoke(revisionEntity);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to read Envers revision", exception);
        }
    }
}
