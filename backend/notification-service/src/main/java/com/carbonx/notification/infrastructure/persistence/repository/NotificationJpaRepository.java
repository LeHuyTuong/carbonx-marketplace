package com.carbonx.notification.infrastructure.persistence.repository;

import com.carbonx.notification.infrastructure.persistence.entity.NotificationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {

    @Query("select n from NotificationJpaEntity n "
            + "where n.userId = :userId or n.companyId = :companyId "
            + "order by n.createdAt desc")
    List<NotificationJpaEntity> findForRecipients(
            @Param("userId") Long userId, @Param("companyId") Long companyId);

    @Query("select n from NotificationJpaEntity n "
            + "where n.id > :lastEventId and (n.userId = :userId or n.companyId = :companyId) "
            + "order by n.id asc")
    List<NotificationJpaEntity> findAfterForRecipients(
            @Param("userId") Long userId, @Param("companyId") Long companyId,
            @Param("lastEventId") long lastEventId);

    @Query("select n from NotificationJpaEntity n "
            + "where n.id = :id and (n.userId = :userId or n.companyId = :companyId)")
    Optional<NotificationJpaEntity> findByIdForRecipients(
            @Param("id") long id, @Param("userId") Long userId, @Param("companyId") Long companyId);

    @Query("select count(n) from NotificationJpaEntity n "
            + "where n.read = false and (n.userId = :userId or n.companyId = :companyId)")
    long countUnreadForRecipients(
            @Param("userId") Long userId, @Param("companyId") Long companyId);
}
