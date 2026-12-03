package bd;

public class MainTestJointure {

	// Mini source de test : sert les tuples d'un tableau, open() remet au début
	static class Source implements Operateur {
		private int[][] data;
		private int pos;

		Source(int[][] data) { this.data = data; }

		public void open() { pos = 0; }

		public Tuple next() {
			if (pos >= data.length) return null;
			Tuple t = new Tuple(data[pos].length);
			for (int i = 0; i < data[pos].length; i++) t.att[i] = data[pos][i];
			pos++;
			return t;
		}

		public void close() { }
	}

	static void test(String titre, int[][] g, int[][] d, int cg, int cd) {
		System.out.println("=== " + titre + " ===");
		Operateur j = new JointureDoubleBoucle(new Source(g), new Source(d), cg, cd);
		int n = 0;
		Tuple res;
		j.open();
		while ((res = j.next()) != null) {
			System.out.println(res);
			n++;
		}
		j.close();
		System.out.println("-> " + n + " résultat(s)\n");
	}

	public static void main(String[] args) {
		int[][] gauche = { {1,10}, {2,20}, {3,30}, {2,21} };
		int[][] droite = { {2,100}, {5,500}, {2,200}, {3,300} };
		int[][] vide = { };
		int[][] sansMatch = { {7,70}, {8,80} };

		test("1. Cas normal (cg=0, cd=0)", gauche, droite, 0, 0);
		test("2. Gauche vide", vide, droite, 0, 0);
		test("3. Droite vide", gauche, vide, 0, 0);
		test("4. Aucune correspondance", gauche, sansMatch, 0, 0);
	}
}