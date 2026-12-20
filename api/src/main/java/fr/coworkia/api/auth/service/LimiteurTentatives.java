package fr.coworkia.api.auth.service;

import java.time.Duration;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;

/**
 * Limite les tentatives de connexion par compte (e-mail) et par adresse IP,
 * avec un seau de jetons Bucket4j pour chacun.
 *
 * Fonctionnement :
 *  1. avant de vérifier le mot de passe, on consomme un jeton dans le seau du compte
 *     puis dans celui de l'IP ; si l'un est vide, on répond 429 sans même vérifier
 *     le mot de passe (le brute force ne peut donc pas continuer) ;
 *  2. si la connexion réussit, on rend les jetons : seuls les échecs sont comptés.
 * La consommation étant atomique, des requêtes envoyées en parallèle ne peuvent
 * pas dépasser la limite.
 *
 * Les seaux sont gardés en mémoire et supprimés après une fenêtre sans activité
 * (Caffeine), ce qui borne la mémoire même si un attaquant essaie des milliers
 * d'e-mails. Avec plusieurs instances de l'API, il faudra un stockage partagé
 * (Bucket4j propose PostgreSQL et Redis) : prévu pour le déploiement national.
 */
@Component
public class LimiteurTentatives {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");
    private static final long TAILLE_MAX_CACHE = 100_000;

    private final LimiteTentativesProperties limites;
    private final Cache<String, Bucket> seauxComptes;
    private final Cache<String, Bucket> seauxIp;

    public LimiteurTentatives(LimiteTentativesProperties limites) {
        this.limites = limites;
        this.seauxComptes = nouveauCache(limites.fenetre());
        this.seauxIp = nouveauCache(limites.fenetre());
    }

    /**
     * Réserve une tentative pour ce compte et cette IP.
     *
     * @throws TropDeTentativesException si l'une des deux limites est atteinte
     */
    public void reserver(String email, String ip) {
        Bucket compte = seauCompte(email);
        ConsumptionProbe essaiCompte = compte.tryConsumeAndReturnRemaining(1);
        if (!essaiCompte.isConsumed()) {
            AUDIT.warn("connexion_bloquee motif=compte ip={}", ip);
            throw new TropDeTentativesException(Duration.ofNanos(essaiCompte.getNanosToWaitForRefill()));
        }

        ConsumptionProbe essaiIp = seauIp(ip).tryConsumeAndReturnRemaining(1);
        if (!essaiIp.isConsumed()) {
            compte.addTokens(1); // la tentative n'a pas eu lieu : on ne la compte pas pour le compte
            AUDIT.warn("connexion_bloquee motif=ip ip={}", ip);
            throw new TropDeTentativesException(Duration.ofNanos(essaiIp.getNanosToWaitForRefill()));
        }
    }

    /** Connexion réussie : le compte repart à zéro et l'essai est rendu à l'IP. */
    public void reussite(String email, String ip) {
        seauxComptes.invalidate(cle(email));
        Bucket seau = seauxIp.getIfPresent(ip);
        if (seau != null) {
            seau.addTokens(1);
        }
    }

    private Bucket seauCompte(String email) {
        return seauxComptes.get(cle(email), k -> nouveauSeau(limites.parCompte()));
    }

    private Bucket seauIp(String ip) {
        return seauxIp.get(ip, k -> nouveauSeau(limites.parIp()));
    }

    /** "Membre@Coworkia.test " et "membre@coworkia.test" partagent le même seau. */
    private static String cle(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Seau de N jetons, entièrement rechargé à la fin de la fenêtre
     * (ex. : 5 essais, puis il faut attendre 15 min).
     */
    private Bucket nouveauSeau(int capacite) {
        return Bucket.builder()
                .addLimit(limite -> limite
                        .capacity(capacite)
                        .refillIntervally(capacite, limites.fenetre()))
                .build();
    }

    private static Cache<String, Bucket> nouveauCache(Duration fenetre) {
        return Caffeine.newBuilder()
                .expireAfterAccess(fenetre)
                .maximumSize(TAILLE_MAX_CACHE)
                .build();
    }
}
