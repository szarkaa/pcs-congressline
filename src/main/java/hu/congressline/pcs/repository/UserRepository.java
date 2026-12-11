package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

    String KEYWORD_MATCH =
        "lower(user.login) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(user.firstName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(user.lastName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(user.email, '')) like lower(concat(:keyword, '%'))";

    Optional<User> findOneByActivationKey(String activationKey);

    List<User> findAllByActivatedIsFalseAndCreatedDateBefore(Instant dateTime);

    Optional<User> findOneByResetKey(String resetKey);

    Optional<User> findOneByEmail(String email);

    Optional<User> findOneByLogin(String login);

    Optional<User> findOneById(Long userId);

    @Query(value = "select user.id from User user where user.login <> 'anonymoususer' and (" + KEYWORD_MATCH + ")",
        countQuery = "select count(user) from User user where user.login <> 'anonymoususer' and (" + KEYWORD_MATCH + ")")
    Page<Long> findAllIds(@Param("keyword") String keyword, Pageable pageable);

    @Query("select distinct user from User user left join fetch user.authorities left join fetch user.congresses where user.id in :ids")
    List<User> findAllEagerlyByIdIn(@Param("ids") List<Long> ids);

    @Query("select distinct user from User user left join fetch user.authorities left join fetch user.congresses congress where exists (select 1 from User u2 "
        + "join u2.congresses c where u2 = user and c.id = :congressId)")
    List<User> findAllEagerlyByCongressId(@Param("congressId") Long congressId);

    @Override
    void delete(User user);

}
