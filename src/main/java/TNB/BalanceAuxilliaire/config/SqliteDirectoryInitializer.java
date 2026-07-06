package TNB.BalanceAuxilliaire.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Configuration;

import java.io.File;

/**
 * SQLite peut creer le fichier .db lui-meme, mais PAS le dossier parent
 * s'il n'existe pas encore. Comme application.properties pointe vers
 * ${user.home}/.balance-auxiliaire/data/balance.db, on doit garantir que
 * ce dossier existe AVANT que le DataSource ne tente d'ouvrir la connexion.
 *
 * BeanFactoryPostProcessor s'execute tres tot dans le cycle de demarrage
 * Spring, avant la creation du DataSource — c'est pourquoi ce mecanisme
 * est utilise plutot qu'un simple @PostConstruct.
 */
@Configuration
public class SqliteDirectoryInitializer implements BeanFactoryPostProcessor {

    @Override
    public void postProcessBeanFactory(org.springframework.beans.factory.config.ConfigurableListableBeanFactory beanFactory) {
        String userHome = System.getProperty("user.home");
        File dataDir = new File(userHome, ".balance-auxiliaire/data");
        if (!dataDir.exists()) {
            boolean created = dataDir.mkdirs();
            if (!created) {
                throw new IllegalStateException(
                        "Impossible de creer le repertoire de donnees local : " + dataDir.getAbsolutePath()
                );
            }
        }
    }
}