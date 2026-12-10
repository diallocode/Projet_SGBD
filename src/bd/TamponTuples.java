package bd;

import java.util.Vector;

public class TamponTuples {
    private int nbTuples;
    public Vector<Tuple> valeurs;


    public TamponTuples(int _nbTuples) {
		this.nbTuples = _nbTuples;
		this.valeurs = new Vector<Tuple>();
	}


    public void addTuples(Tuple t){
        this.valeurs.add(t);
    }

    public Tuple retTuples(){
        return this.valeurs.remove(0);
    }

    public boolean estVide(){
        return valeurs.isEmpty();
    }

    public int getnbTuples(){
        return this.nbTuples;
    }

    public void viderTampon(){
        this.valeurs.clear();
    }

}
