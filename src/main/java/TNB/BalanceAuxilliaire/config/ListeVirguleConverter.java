package TNB.BalanceAuxilliaire.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Convertit un champ texte du formulaire (ex. "ADMIS, ADMTVA, CM000594") en
 * List<String> lors du binding.
 *
 * Sans ce convertisseur, quand un seul paramètre de requête "matricules" arrive
 * pour un champ de type List<String> (cas de l'<input type="text"> du formulaire,
 * par opposition à un <select multiple> qui envoie plusieurs paramètres du même
 * nom), Spring MVC place la chaîne entière comme UNIQUE élément de la liste :
 *   matricules = ["ADMIS, ADMTVA, CM000594"]   ← faux, une seule "valeur"
 * au lieu de :
 *   matricules = ["ADMIS", "ADMTVA", "CM000594"]   ← ce qu'on veut
 *
 * Spring Boot détecte automatiquement tout bean Converter et l'enregistre dans le
 * ConversionService utilisé par le data binding MVC — aucune configuration
 * supplémentaire n'est nécessaire, il suffit que la classe soit dans le package
 * scanné (TNB.BalanceAuxilliaire.*).
 *
 * S'applique à FiltreRequest.matricules() (et à tout autre champ List<String>
 * du même style, ex. si un jour "collectifs" recevait aussi une saisie texte
 * libre en plus du <select multiple>).
 */
@Component
public class ListeVirguleConverter implements Converter<String, List<String>> {

    @Override
    public List<String> convert(String source) {
        if (source == null || source.isBlank()) {
            return List.of();
        }
        return Arrays.stream(source.split(","))
                .map(String::trim)
                .filter(valeur -> !valeur.isEmpty())
                .distinct()
                .toList();
    }
}