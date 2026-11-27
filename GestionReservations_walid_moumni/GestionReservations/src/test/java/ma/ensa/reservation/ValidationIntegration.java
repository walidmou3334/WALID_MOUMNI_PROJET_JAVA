package ma.ensa.reservation;

import ma.ensa.reservation.client.ReservationClient;
import ma.ensa.reservation.network.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import static ma.ensa.reservation.network.Request.Operation.*;

/** Lancer après le serveur et sur une base de démonstration. Nettoie les réservations créées. */
public class ValidationIntegration {
    private static void verifier(boolean ok,String nom){if(!ok)throw new AssertionError(nom);System.out.println("OK : "+nom);}
    private static Response envoyer(ReservationClient c,Request r)throws Exception{return c.envoyer(r);}
    private static int id(Response r){return Integer.parseInt(r.message().substring(r.message().lastIndexOf('=')+1).trim());}
    public static void main(String[] args)throws Exception{
        String hote=args.length>0?args[0]:"127.0.0.1";
        ExecutorService pool=Executors.newFixedThreadPool(3);
        List<Integer> ids=new ArrayList<>();
        try(ReservationClient admin=new ReservationClient(hote,5000);ReservationClient user=new ReservationClient(hote,5000);ReservationClient test=new ReservationClient(hote,5000)){
            try {
                verifier(!envoyer(user,Request.login("user@reserva.test","incorrect")).succes(),"Mot de passe incorrect refusé");
                verifier(envoyer(admin,Request.login("admin@reserva.test","Admin123!")).succes(),"Admin connecté");
                verifier(envoyer(user,Request.login("user@reserva.test","User123!")).succes(),"Utilisateur connecté");
                verifier(envoyer(test,Request.login("test@reserva.test","User123!")).succes(),"Troisième client connecté");
                verifier(!envoyer(user,Request.salle(AJOUTER_SALLE,0,"Interdit","Cours",12,true)).succes(),"Autorisation admin côté serveur");
                String nom="Test-"+UUID.randomUUID();
                verifier(envoyer(admin,Request.salle(AJOUTER_SALLE,0,nom,"Test",12,true)).succes(),"Ajout salle de test");
                int salle=Arrays.stream(envoyer(admin,Request.simple(SALLES,0)).lignes()).filter(s->s[1].equals(nom)).mapToInt(s->Integer.parseInt(s[0])).findFirst().orElseThrow();
                try {
                    verifier(envoyer(admin,Request.salle(MODIFIER_SALLE,salle,nom,"Test",15,true)).succes(),"Modification salle");
                    String date=LocalDate.now().plusDays(20).toString();
                    CyclicBarrier depart=new CyclicBarrier(3);
                    List<Future<Response>> demandes=new ArrayList<>();
                    for(ReservationClient c:List.of(admin,user,test)) demandes.add(pool.submit(()->{depart.await(5,TimeUnit.SECONDS);return envoyer(c,Request.reservation(AJOUTER_RESERVATION,0,salle,date,"09:00","10:00","Test concurrence"));}));
                    List<Response> resultats=new ArrayList<>();
                    for(Future<Response> f:demandes){Response r=f.get(20,TimeUnit.SECONDS);resultats.add(r);if(r.succes())ids.add(id(r));}
                    verifier(ids.size()==1 && resultats.stream().filter(r->!r.succes()&&r.message().contains("indisponible")).count()==2,"Trois demandes simultanées : un seul succès");
                    int reservation=ids.getFirst();
                    verifier(envoyer(admin,Request.reservation(MODIFIER_RESERVATION,reservation,salle,date,"10:00","11:00","Modifié")).succes(),"Modification réservation");
                    verifier(envoyer(admin,Request.simple(ANNULER_RESERVATION,reservation)).succes(),"Annulation réservation");
                    verifier(envoyer(admin,Request.reservation(DISPONIBILITE,0,salle,date,"10:00","11:00","")).succes(),"Créneau libéré");
                    verifier(envoyer(admin,Request.simple(SUPPRIMER_RESERVATION,reservation)).succes(),"Suppression réservation"); ids.remove(Integer.valueOf(reservation));
                } finally {
                    for(int r:ids) envoyer(admin,Request.simple(SUPPRIMER_RESERVATION,r));
                    verifier(envoyer(admin,Request.simple(SUPPRIMER_SALLE,salle)).succes(),"Suppression salle de test");
                }
            } finally {pool.shutdownNow();}
        } finally {pool.shutdownNow();}
    }
}
