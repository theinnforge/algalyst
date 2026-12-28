package com.algalyst.business;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class Onboarding {
  record Input(
      @NotBlank @Size(max = 120) String businessName,
      @NotBlank @Size(max = 120) String propertyName,
      @NotNull @Size(max = 64) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*") String registrationSlug,
      @NotNull @Size(max = 64) String timeZone,
      @NotNull UUID ownerId) {}

  record Summary(UUID id, UUID propertyId, long enrolledAt, Input enrollment) {}

  private final JdbcTemplate jdbc;

  Onboarding(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Transactional
  public Summary create(UUID actor, UUID key, String requestId, Input input) {
    if (!ZoneId.getAvailableZoneIds().contains(input.timeZone())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
    UUID id = UUID.randomUUID();
    int inserted =
        jdbc.update(
            """
            INSERT INTO businesses(id,name,created_by,onboarding_key) VALUES (?,?,?,?)
            ON CONFLICT (created_by,onboarding_key) DO NOTHING
            """,
            id,
            input.businessName(),
            actor,
            key);
    if (inserted == 0) {
      UUID previous =
          jdbc.queryForObject(
              "SELECT id FROM businesses WHERE created_by=? AND onboarding_key=?",
              UUID.class,
              actor,
              key);
      Summary existing = get(previous);
      if (!existing.enrollment().equals(input))
        throw new ResponseStatusException(HttpStatus.CONFLICT);
      return existing;
    }
    UUID property = UUID.randomUUID();
    UUID membership = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO properties(id,business_id,name,registration_slug,time_zone)
        VALUES (?,?,?,?,?)
        """,
        property,
        id,
        input.propertyName(),
        input.registrationSlug(),
        input.timeZone());
    jdbc.update(
        "INSERT INTO business_memberships(id,business_id,user_id,role) VALUES (?,?,?,'OWNER')",
        membership,
        id,
        input.ownerId());
    jdbc.update(
        """
        INSERT INTO onboarding_events(id,business_id,property_id,membership_id,actor_id,request_id)
        VALUES (?,?,?,?,?,?)
        """,
        UUID.randomUUID(),
        id,
        property,
        membership,
        actor,
        requestId);
    return get(id);
  }

  Summary get(UUID id) {
    return jdbc
        .query(
            """
            SELECT b.id, p.id, p.enrolled_at, b.name, p.name, p.registration_slug, p.time_zone, m.user_id
            FROM onboarding_events e
            JOIN businesses b ON b.id=e.business_id
            JOIN properties p ON p.id=e.property_id
            JOIN business_memberships m ON m.id=e.membership_id
            WHERE b.id=? AND b.archived_at IS NULL
            """,
            (rs, row) ->
                new Summary(
                    rs.getObject(1, UUID.class),
                    rs.getObject(2, UUID.class),
                    rs.getObject(3, OffsetDateTime.class).toInstant().toEpochMilli(),
                    new Input(
                        rs.getString(4),
                        rs.getString(5),
                        rs.getString(6),
                        rs.getString(7),
                        rs.getObject(8, UUID.class))),
            id)
        .stream()
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }
}
