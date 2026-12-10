package bd;


import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

public class JointureIndex implements Operateur{
    private Operateur opg;
    private int numColonne;
    private IndexHachage indexDroite;
    private TableDisque t;
    private Tuple gauche;
    private RandomAccessFile in;
    private List<Integer> liste;
    private int indexCourant;


    public JointureIndex(TableDisque _t, Operateur _opg, IndexHachage _indexD, int _colGauche){
        this.opg = _opg;
        this.t = _t;
        this.numColonne = _colGauche;
        this.indexDroite = _indexD;
    }


    @Override
    public Tuple next(){
            while(indexCourant >= liste.size()) {
                try {
                    gauche = this.opg.next();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                if (gauche == null) {
                    return null; 
                } 

                int valeurLu = gauche.att[numColonne];

                liste = indexDroite.rechercheParEgalite(valeurLu);
                this.indexCourant = 0;
            }

            int size_tuple_final = this.t.getnbAtt()+this.gauche.att.length;
            Tuple res = new Tuple(size_tuple_final);

            long position = liste.get(this.indexCourant)*4L*this.t.getnbAtt();
           
            for(int i = 0; i < this.gauche.att.length; i++){
                res.att[i] = gauche.att[i];
            }
            

            try {
                in.seek(position);
            } catch (IOException e) {
                e.printStackTrace();
            }

            for(int j = this.gauche.att.length; j < size_tuple_final; j++){
                try {
                    res.att[j] = in.readInt();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            this.indexCourant++;
            return res;
        }




    @Override
    public void open(){
        this.indexCourant = 0;
        this.gauche = null;
        this.liste = new ArrayList<>();

        try {
            this.opg.open();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }

        try {
            this.in = new RandomAccessFile(this.t.getName(), "r");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public void close() {
        this.opg.close();
		this.gauche = null;
        if (this.in != null) {
            try {
                this.in.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            this.in = null;
        }
    }
    
}
