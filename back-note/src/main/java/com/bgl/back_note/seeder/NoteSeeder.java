package com.bgl.back_note.seeder;

import com.bgl.back_note.entities.NoteEntity;
import com.bgl.back_note.repository.NoteRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.mode", havingValue = "MOCKUP")
public class NoteSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(NoteSeeder.class);

    private record CaseSummary(Long id, String lastName) {
    }

    private record SeedNote(String lastName, String note) {
    }

    private static final List<SeedNote> NOTES = List.of(
            new SeedNote("TestNone",
                    "Le patient déclare qu'il 'se sent très bien' Poids égal ou inférieur au poids recommandé"),
            new SeedNote("TestBorderline",
                    "Le patient déclare qu'il ressent beaucoup de stress au travail Il se plaint également que son audition est anormale dernièrement"),
            new SeedNote("TestBorderline",
                    "Le patient déclare avoir fait une réaction aux médicaments au cours des 3 derniers mois Il remarque également que son audition continue d'être anormale"),
            new SeedNote("TestInDanger",
                    "Le patient déclare qu'il fume depuis peu"),
            new SeedNote("TestInDanger",
                    "Le patient déclare qu'il est fumeur et qu'il a cessé de fumer l'année dernière Il se plaint également de crises d’apnée respiratoire anormales Tests de laboratoire indiquant un taux de cholestérol LDL élevé"),
            new SeedNote("TestEarlyOnset",
                    "Le patient déclare qu'il lui est devenu difficile de monter les escaliers Il se plaint également d’être essoufflé Tests de laboratoire indiquant que les anticorps sont élevés Réaction aux médicaments"),
            new SeedNote("TestEarlyOnset",
                    "Le patient déclare qu'il a mal au dos lorsqu'il reste assis pendant longtemps"),
            new SeedNote("TestEarlyOnset",
                    "Le patient déclare avoir commencé à fumer depuis peu Hémoglobine A1C supérieure au niveau recommandé"),
            new SeedNote("TestEarlyOnset",
                    "Taille, Poids, Cholestérol, Vertige et Réaction,")
    );

    private final NoteRepository noteRepository;
    private final RestClient caseClient;
    private final String jwtSecret;
    private final boolean reset;

    public NoteSeeder(NoteRepository noteRepository,
                      RestClient.Builder builder,
                      @Value("${case.url}") String caseUrl,
                      @Value("${jwt.secret}") String jwtSecret,
                      @Value("${SEEDER_RESET:false}") boolean reset) {
        this.noteRepository = noteRepository;
        this.caseClient = builder.baseUrl(caseUrl).build();
        this.jwtSecret = jwtSecret;
        this.reset = reset;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (reset) {
            log.warn("Reinitialisation des notes activee");
            noteRepository.deleteAll();
        } else if (noteRepository.count() != 0) {
            log.info("Notes de demonstration non creees : la base contient deja des notes");
            return;
        }

        Map<String, Long> patientIds;
        try {
            patientIds = fetchPatientIdsByLastName();
        } catch (RuntimeException e) {
            log.error("Notes de demonstration non creees : impossible de recuperer les patients depuis back-case", e);
            return;
        }

        List<NoteEntity> notes = new ArrayList<>();
        for (SeedNote seed : NOTES) {
            Long patientId = patientIds.get(seed.lastName());
            if (patientId == null) {
                log.warn("Patient {} introuvable dans back-case, note ignoree", seed.lastName());
                continue;
            }
            NoteEntity note = new NoteEntity();
            note.setPatientId(patientId);
            note.setPatientNote(seed.note());
            notes.add(note);
        }
        noteRepository.saveAll(notes);
        log.info("Notes de demonstration creees : {}", notes.size());
    }

    private Map<String, Long> fetchPatientIdsByLastName() {
        List<CaseSummary> cases = caseClient.get()
                .uri("/cases")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceToken())
                .retrieve()
                .body(new ParameterizedTypeReference<List<CaseSummary>>() {
                });
        if (cases == null) {
            return Map.of();
        }
        return cases.stream().collect(Collectors.toMap(CaseSummary::lastName, CaseSummary::id, (a, b) -> a));
    }

    // Short-lived token signed with the shared HS256 secret that back-case validates.
    private String serviceToken() {
        var key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("note-seeder")
                .issuedAt(now)
                .expiresAt(now.plus(5, ChronoUnit.MINUTES))
                .claim("roles", List.of("ADMIN"))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
