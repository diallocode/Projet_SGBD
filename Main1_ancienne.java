package bd;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main1 {

	public static void main(String[] args) throws IOException {
		// Création des données
		TableMemoire r = new TableMemoire(5);
		r.randomize(500);
		Tuple res = null; // Utile pour obtenir le résultat plus bas

		
		// Construction de la requête req

		FullScanTableMemoire t = new FullScanTableMemoire(r);
		FiltreEgalite f = new FiltreEgalite(t, 2, 5);
		FiltreEgalite g = new FiltreEgalite(f, 3, 4);
		Operateur req = g;

		
		// Execution de la requête
		System.out.println(req.toString());
		req.open();
		while((res = req.next())!=null) {
			System.out.println(res);
		}
		req.close();
		
		// Exécution de la requête FullScan de toute la table
		req = t; // Définition de la requête
		// Exécution
		System.out.println(req.toString());
		req.open();
		while((res = req.next())!=null) {
			System.out.println(res);
		}
		req.close();
		

		// Exécution de la requête Projection de toute la table
		Operateur op = t;
		int []indices = {3,4};
		Projection p = new Projection(op, indices);

		p.open();
		while ((res = p.next()) != null) {
			System.out.println(res);
		}
		p.close();
		
	    // Exécution de la requête jointureDoubleBoucle
		Operateur cpg = t;
		Operateur cpd = f;
		int cg = 3;
		int cd = 1;
		JointureDoubleBoucle j = new JointureDoubleBoucle(cpg,cpd,cg,cd);
		System.out.println("Début de la jointure double boucle");
		j.open();
		while((res = j.next())!=null){
			System.out.println(res);
		}
	    j.close();



		System.out.println("Début de TableDisque");
		TableDisque d = new TableDisque("fichier", 3);
		d.randomize(10);

		FullScanDisque ar = new FullScanDisque(d);
		Operateur oper = ar;

		oper.open();
		while ((res = oper.next()) != null) {
			System.out.println(res);
		}
		oper.close();

		System.out.println("Début de IndexHachage");
		IndexHachage in = new IndexHachage(2,d);
		in.index();
		System.out.println(in);
		List<Integer> l = new ArrayList<>();
		System.out.println("Test de rechercheParEgalité");
		 l = in.rechercheParEgalite(9);
		 System.out.println(l);







	}
        

}
