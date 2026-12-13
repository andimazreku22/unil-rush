package unil.rush.ui;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.primefaces.PrimeFaces;
import unil.rush.client.UnilRushClient;
import unil.rush.domain.DefeatCause;
import unil.rush.domain.Run;
import unil.rush.domain.RunEvent;
import unil.rush.domain.WarningCause;
import unil.rush.domain.RunStatus;
import unil.rush.domain.Weather;

import java.io.Serializable;
import java.util.UUID;
import java.util.List;

@SessionScoped
@Named
public class PlayBean implements Serializable {
    private static final long serialVersionUID = 1L;
    @Inject
    private UnilRushClient client;
    @Inject
    private LoginBean loginBean;

    private Run currentRun;
    private Weather weather;
    private String message;
    private List<RunEvent> events = List.of();

    public List<RunEvent> getEvents() {
        return events;
    }

    private void refreshEvents() {
        try {
            events = currentRun == null ? List.of() : client.getRunEvents(currentRun.getRunID());
        } catch (RuntimeException e) {
            events = List.of();
        }
    }
    // le jeu (tout est dans Jeu.java)
    private Jeu jeu = new Jeu();

    public Run getCurrentRun() {
        return currentRun;
    }

    public Jeu getJeu() {
        return jeu;
    }

    public Weather getWeather() {
        return weather;
    }

    public String getMessage() {
        return message;
    }

    public void newRun()
    {
        UUID playerId = loginBean.getCurrentPlayer().getPlayerID();
        if (currentRun != null && currentRun.getStatus() == RunStatus.IN_PROGRESS
                && playerId.equals(currentRun.getPlayerID())) {
            Run abandoned = client.abandon(currentRun.getRunID());
            if (abandoned == null) {
                problemeServeur("impossible d'abandonner cette partie");
                return;
            }
            currentRun = abandoned;
            jeu.finDePartie(currentRun);
            refreshEvents();
        }
        Run run = client.createRun(playerId);

        if (run == null)
            message = "impossible de lancer la partie";
        else
        {
            currentRun = run;
            refreshEvents();
            // la météo c'est juste pour le décor
            try { weather = client.getWeather(); }
            catch (RuntimeException e) { weather = Weather.CLEAR; }
            message = null;
            jeu.preparerJournee(currentRun, weather);
        }

    }

    public int getWarningPercent()
    {
        return ((currentRun.getWarnings()*100)/3) ;

    }

    // le p:poll de Play.xhtml appelle sa toutes les 16 ms
    public void tick()
    {
        if (!jeu.isEnJeu() || jeu.isEnPause())
            return;
        String evenement = jeu.avancer();
        if (!evenement.equals(""))
        {
            // on dit au serveur ce qui s'est passé
            if (evenement.equals("arrive") && jeu.isEnRetard())
                warning(WarningCause.LATE);
            if (evenement.equals("chope"))
                warning(WarningCause.CAUGHT);
            if (evenement.equals("trou"))
                fell();
            if (evenement.equals("gagne"))
                dayWon();
            // apres soit c'est fini, soit apres le "Bien joué" on passe au jour suivant
            if (currentRun == null || currentRun.getStatus() != RunStatus.IN_PROGRESS)
                jeu.finDePartie(currentRun);
            else if (evenement.equals("jourSuivant"))
                jeu.preparerJournee(currentRun, weather);
            PrimeFaces.current().ajax().update("jeuForm:tableau", "jeuForm:message");
        }
        // on redessine l'ecran
        PrimeFaces.current().ajax().update("jeuForm:ecran");
    }

    // quand on appuie sur espace (p:hotkey)
    public void espace()
    {
        jeu.espace();
    }

    // bouton Pause ou touche P
    public void pause()
    {
        jeu.pause();
    }

    // la barre est pleine au cours -> jour gagné
    public void dayWon()
    {
        if (currentRun == null)
            return;
        Run run = client.nextDay(currentRun.getRunID());
        if(run == null)
            problemeServeur("impossible de passer un jour");
        else
        {
            currentRun = run;
            refreshEvents();
            message = null;
        }
    }

    // en retard au cours ou chopé par le prof avec l'ordi (au 3e le serveur met EXPELLED)
    public void warning(WarningCause cause)
    {
        if (currentRun == null)
            return;
        Run run = client.addWarning(currentRun.getRunID(), cause);
        if(run == null)
            problemeServeur("impossible d'ajouter un avertissement");
        else
        {
            currentRun = run;
            refreshEvents();
            message = null;
        }
    }

    // tombé dans un trou
    public void fell()
    {
        if (currentRun == null)
            return;
        Run run = client.lose(currentRun.getRunID(), DefeatCause.FELL);
        if(run == null)
            problemeServeur("impossible de perdre cette partie");
        else
        {
            currentRun = run;
            refreshEvents();
            message = null;
        }
    }

    public void abandon()
    {
        if (currentRun == null)
            return;
        Run run = client.abandon(currentRun.getRunID());
        if(run == null)
            problemeServeur("impossible d'abandonner cette partie");
        else
        {
            currentRun = run;
            refreshEvents();
            jeu.finDePartie(currentRun);
            message = "Partie abandonnée";
        }
    }

    // si le serveur connait plus la partie on l'oublie
    private void problemeServeur(String texte)
    {
        message = texte + " : relance une nouvelle partie";
        currentRun = null;
        events = List.of();
        jeu.finDePartie(null);
    }

}
