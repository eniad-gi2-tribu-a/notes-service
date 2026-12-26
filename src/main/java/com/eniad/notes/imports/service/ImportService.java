package com.eniad.notes.imports.service;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.imports.batch.FormatPvException;
import com.eniad.notes.imports.batch.ImportPvJobLauncher;
import com.eniad.notes.imports.domain.FichierImport;
import com.eniad.notes.imports.repository.FichierImportRepository;
import com.eniad.notes.imports.controle.ContexteControle;
import com.eniad.notes.imports.controle.ControleImport;
import com.eniad.notes.imports.controle.Signalement;
import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.dto.PageLignesImport;
import com.eniad.notes.imports.dto.RattachementRequest;
import com.eniad.notes.imports.dto.RattachementRequest.Rattachement;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import com.eniad.notes.imports.domain.NoteImport;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.dto.PvResume;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class ImportService {

    static final String FICHIER_VIDE = "FICHIER_VIDE";
    static final String FICHIER_TROP_VOLUMINEUX = "FICHIER_TROP_VOLUMINEUX";
    static final String FICHIER_ILLISIBLE = "FICHIER_ILLISIBLE";
    static final String FORMAT_PV_INVALIDE = "FORMAT_PV_INVALIDE";
    static final String IMPORT_INTROUVABLE = "IMPORT_INTROUVABLE";
    static final String IMPORT_NON_MODIFIABLE = "IMPORT_NON_MODIFIABLE";
    static final String IMPORT_BLOQUE = "IMPORT_BLOQUE";
    static final String RATTACHEMENT_INVALIDE = "RATTACHEMENT_INVALIDE";

    /** Controles relances apres un rattachement : ils dependent du numero retenu. */
    static final Set<CodeAnomalie> CONTROLES_RATTACHEMENT =
            Set.of(CodeAnomalie.NUMERO_DUPLIQUE, CodeAnomalie.ETUDIANT_INCONNU);

    /** Controles relances a la validation : ils dependent de donnees qui ont pu changer depuis le depot. */
    static final Set<CodeAnomalie> CONTROLES_VALIDATION =
            Set.of(CodeAnomalie.PV_DEJA_IMPORTE, CodeAnomalie.ETUDIANT_INCONNU);

    private static final int NOM_FICHIER_MAX = 255;

    private final ImportPvRepository importPvRepository;
    private final AnomalieImportRepository anomalieRepository;
    private final LigneImportRepository ligneRepository;
    private final ProcesVerbalRepository pvRepository;
    private final FichierImportRepository fichierRepository;
    private final ImportPvJobLauncher jobLauncher;
    private final TransactionTemplate transaction;
    private final TransactionTemplate lectureSeule;
    private final List<ControleImport> controles;
    private final EniadProperties properties;
    private final Clock clock;

    /** Les controles sont injectes dans l'ordre de leur @Order. */
    @Autowired
    public ImportService(ImportPvRepository importPvRepository, AnomalieImportRepository anomalieRepository,
                         LigneImportRepository ligneRepository, ProcesVerbalRepository pvRepository,
                         FichierImportRepository fichierRepository, ImportPvJobLauncher jobLauncher,
                         List<ControleImport> controles, EniadProperties properties,
                         PlatformTransactionManager transactionManager) {
        this(importPvRepository, anomalieRepository, ligneRepository, pvRepository, fichierRepository, jobLauncher,
                controles, properties, transactionManager, Clock.systemUTC());
    }

    ImportService(ImportPvRepository importPvRepository, AnomalieImportRepository anomalieRepository,
                  LigneImportRepository ligneRepository, ProcesVerbalRepository pvRepository,
                  FichierImportRepository fichierRepository, ImportPvJobLauncher jobLauncher,
                  List<ControleImport> controles, EniadProperties properties,
                  PlatformTransactionManager transactionManager, Clock clock) {
        this.importPvRepository = importPvRepository;
        this.anomalieRepository = anomalieRepository;
        this.ligneRepository = ligneRepository;
        this.pvRepository = pvRepository;
        this.fichierRepository = fichierRepository;
        this.jobLauncher = jobLauncher;
        this.controles = List.copyOf(controles);
        this.properties = properties;
        this.transaction = new TransactionTemplate(transactionManager);
        this.lectureSeule = new TransactionTemplate(transactionManager);
        this.lectureSeule.setReadOnly(true);
        this.clock = clock;
    }

    /**
     * Depot d'un fichier Digit Round : controle de taille, empreinte SHA-256, enregistrement de
     * l'import au statut EN_CONTROLE avec le contenu du fichier, puis job importPvJob (encodage,
     * en-tete, lignes, controles), chaque etape dans sa propre transaction. Renvoie le rapport
     * relu en base. Rien n'est ecrit dans les PV.
     *
     * <p>Pas de transaction englobante : les etapes du job doivent voir l'import enregistre et
     * valider leurs ecritures. Un fichier qui n'est pas un PV est refuse (400) et son import supprime.
     */
    public ImportRapport deposer(MultipartFile fichier, String auteur) {
        if (fichier == null || fichier.isEmpty()) {
            throw new ImportException(HttpStatus.BAD_REQUEST, FICHIER_VIDE, "Le fichier est vide ou absent");
        }
        long tailleMax = properties.getImport().tailleMaxOctets();
        if (fichier.getSize() > tailleMax) {
            throw new ImportException(HttpStatus.CONTENT_TOO_LARGE, FICHIER_TROP_VOLUMINEUX,
                    "Le fichier fait %d octets ; la taille maximale est de %d Ko"
                            .formatted(fichier.getSize(), properties.getImport().getTailleMaxKo()));
        }
        byte[] contenu = lire(fichier);

        // PostgreSQL garde les microsecondes : la date renvoyee au depot est celle relue ensuite.
        ImportPv nouveau = new ImportPv(nomFichier(fichier), contenu.length, sha256(contenu), auteur,
                clock.instant().truncatedTo(ChronoUnit.MICROS));
        long id = transaction.execute(t -> {
            ImportPv importPv = importPvRepository.save(nouveau);
            fichierRepository.save(new FichierImport(importPv.getId(), contenu));
            return importPv.getId();
        });

        try {
            jobLauncher.lancer(id);
        } catch (FormatPvException e) {
            supprimer(id);
            throw new ImportException(HttpStatus.BAD_REQUEST, FORMAT_PV_INVALIDE, e.getMessage());
        } catch (RuntimeException e) {
            supprimer(id);
            throw e;
        }
        return lectureSeule.execute(t -> rapport(id));
    }

    /** Import refuse : la base supprime avec lui son fichier, ses lignes et ses anomalies (ON DELETE CASCADE). */
    private void supprimer(long id) {
        transaction.executeWithoutResult(t -> importPvRepository.deleteById(id));
    }

    /** lireImport : l'import et toutes ses anomalies (de fichier d'abord, puis par ligne). */
    @Transactional(readOnly = true)
    public ImportRapport rapport(long id) {
        ImportPv importPv = importPvRepository.findById(id).orElseThrow(() -> introuvable(id));
        return ImportRapport.of(importPv, anomalieRepository.findRapport(id));
    }

    /** listerLignesImport : apercu pagine des lignes lues, par numero de ligne. */
    @Transactional(readOnly = true)
    public PageLignesImport lignes(long id, int page, int size) {
        if (!importPvRepository.existsById(id)) {
            throw introuvable(id);
        }
        return PageLignesImport.of(ligneRepository.findByImportPvIdOrderByLigneFichierAsc(id, PageRequest.of(page, size)));
    }

    /**
     * rattacherLignes : fixe le numero d'etudiant de chaque ligne indiquee, puis relance
     * NUMERO_DUPLIQUE et ETUDIANT_INCONNU. Renvoie le rapport mis a jour.
     *
     * @throws ImportException 404 import inconnu, 409 import non EN_CONTROLE,
     *                         400 ligne inconnue ou rattachee deux fois
     */
    @Transactional
    public ImportRapport rattacher(long id, RattachementRequest requete) {
        ImportPv importPv = enControle(id);

        Map<Integer, String> numeroParLigne = new LinkedHashMap<>();
        Set<Integer> enDouble = new TreeSet<>();
        for (Rattachement r : requete.rattachements()) {
            if (numeroParLigne.put(r.ligneFichier(), r.etudiantNumero().strip()) != null) {
                enDouble.add(r.ligneFichier());
            }
        }
        if (!enDouble.isEmpty()) {
            throw new ImportException(HttpStatus.BAD_REQUEST, RATTACHEMENT_INVALIDE,
                    "Ligne(s) rattachée(s) plusieurs fois : " + enDouble);
        }

        List<LigneImport> lignes = ligneRepository.findAllByImportPvIdOrderByLigneFichierAsc(id);
        Map<Integer, LigneImport> parNumeroDeLigne = lignes.stream()
                .collect(Collectors.toMap(LigneImport::getLigneFichier, l -> l));
        Set<Integer> inconnues = new TreeSet<>(numeroParLigne.keySet());
        inconnues.removeAll(parNumeroDeLigne.keySet());
        if (!inconnues.isEmpty()) {
            throw new ImportException(HttpStatus.BAD_REQUEST, RATTACHEMENT_INVALIDE,
                    "Ligne(s) absente(s) de l'import %d : %s".formatted(id, inconnues));
        }

        numeroParLigne.forEach((ligne, numero) -> parNumeroDeLigne.get(ligne).rattacher(numero));
        recontroler(importPv, lignes, CONTROLES_RATTACHEMENT);
        return ImportRapport.of(importPv, anomalieRepository.findRapport(id));
    }

    /**
     * validerImport : cree le PV et ses notes en une transaction, puis passe l'import a VALIDE.
     * PV_DEJA_IMPORTE et ETUDIANT_INCONNU sont d'abord relances ; leur resultat est garde meme
     * si la validation est refusee.
     *
     * @throws ImportException 404 import inconnu, 409 import non EN_CONTROLE ou anomalie BLOQUANT non resolue
     */
    @Transactional(noRollbackFor = ImportException.class)
    public PvResume valider(long id) {
        ImportPv importPv = enControle(id);
        List<LigneImport> lignes = ligneRepository.findAllByImportPvIdOrderByLigneFichierAsc(id);
        recontroler(importPv, lignes, CONTROLES_VALIDATION);

        long bloquantes = anomalieRepository.countByImportPvIdAndGraviteAndResolueFalse(id, Gravite.BLOQUANT);
        if (bloquantes > 0) {
            throw new ImportException(HttpStatus.CONFLICT, IMPORT_BLOQUE,
                    "Il reste %d anomalie(s) BLOQUANT non résolue(s)".formatted(bloquantes));
        }

        ProcesVerbal pv = ProcesVerbal.depuisDigitRound(importPv.getId(), importPv.getAnneeUniversitaire(),
                importPv.getObjetElp(), importPv.getSession(), importPv.getNumeroPv(), importPv.getDateEdition());
        for (LigneImport ligne : lignes) {
            LignePv lignePv = pv.ajouterLigne(ligne.getLigneFichier(), ligne.numeroEffectif(), ligne.getNomLu(),
                    ligne.getPrenomLu(), ligne.getNoteSemestreSource(), ligne.getResultatSource());
            for (NoteImport note : ligne.getNotes()) {
                lignePv.ajouterNote(note.getElementCode(), note.getValeur(), note.getResultatSource());
            }
        }
        pv = pvRepository.save(pv);
        importPv.valider();
        return PvResume.of(pv);
    }

    /**
     * annulerImport : passe l'import a ANNULE. Ses lignes et anomalies sont gardees pour
     * l'historique ; le meme fichier peut etre redepose.
     *
     * @throws ImportException 404 import inconnu, 409 import non EN_CONTROLE
     */
    @Transactional
    public void annuler(long id) {
        enControle(id).annuler();
    }

    private ImportPv enControle(long id) {
        ImportPv importPv = importPvRepository.findById(id).orElseThrow(() -> introuvable(id));
        if (!importPv.estEnControle()) {
            throw new ImportException(HttpStatus.CONFLICT, IMPORT_NON_MODIFIABLE,
                    "L'import %d est %s : il ne peut plus être modifié".formatted(id, importPv.getStatut()));
        }
        return importPv;
    }

    /** Remplace les anomalies des codes donnes par le resultat de leurs controles. */
    private void recontroler(ImportPv importPv, List<LigneImport> lignes, Set<CodeAnomalie> codes) {
        anomalieRepository.supprimerParCodes(importPv.getId(), List.copyOf(codes));
        ContexteControle contexte = new ContexteControle(importPv, lignes);
        for (ControleImport controle : controles) {
            if (codes.contains(controle.code())) {
                for (Signalement s : controle.controler(contexte)) {
                    anomalieRepository.save(new AnomalieImport(importPv, s.ligneFichier(), s.code(), s.message()));
                }
            }
        }
    }

    private static ImportException introuvable(long id) {
        return new ImportException(HttpStatus.NOT_FOUND, IMPORT_INTROUVABLE, "Import introuvable : " + id);
    }

    private static byte[] lire(MultipartFile fichier) {
        try {
            return fichier.getBytes();
        } catch (IOException e) {
            throw new ImportException(HttpStatus.BAD_REQUEST, FICHIER_ILLISIBLE, "Le fichier n'a pas pu etre lu");
        }
    }

    private static String nomFichier(MultipartFile fichier) {
        String nom = StringUtils.getFilename(StringUtils.cleanPath(
                fichier.getOriginalFilename() == null ? "" : fichier.getOriginalFilename()));
        if (nom == null || nom.isBlank()) {
            nom = "fichier";
        }
        return nom.length() <= NOM_FICHIER_MAX ? nom : nom.substring(0, NOM_FICHIER_MAX);
    }

    private static String sha256(byte[] contenu) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
