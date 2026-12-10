package bd;

import java.io.*;

public class FullScanDisque_4 implements Operateur{
    private TableDisque r;
    private int position;
    private int nbTuples;
    private DataInputStream in;
    private TamponTuples tampon;
    private int compteur_next;
    private int compteur_tuples;
    private int compteur_blocs;


    public FullScanDisque_4(TableDisque _r, TamponTuples _tampon){
        this.r = _r;
        this.tampon = _tampon;
    }



    @Override
    public Tuple next() {
        this.compteur_next++;
        if(this.tampon.estVide()){
            try {
                remplissageTampon();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (this.tampon.estVide()) {
            return null;
        }
        Tuple t = this.tampon.retTuples();
        return t;
    }



    public void remplissageTampon () throws IOException{
         if(this.position < this.nbTuples){
            int nbTup_lire = 0;
            int res_a_lire = this.nbTuples - this.position;
            
            if (res_a_lire < this.tampon.getnbTuples()) {
                nbTup_lire = res_a_lire;
            }
            else{
                nbTup_lire = this.tampon.getnbTuples();
            }
            this.compteur_blocs++;
            for(int k = 0; k < nbTup_lire; k++){
                Tuple t = new Tuple(r.getnbAtt());
                int i = 0;
                while (i < r.getnbAtt()) {
                    t.att[i] = this.in.readInt();
                    i++;
                }
                this.compteur_tuples++;
                this.position++;
                tampon.addTuples(t);
            }
        }
    }



    @Override
    public void open(){
        this.position = 0;
        this.nbTuples = this.r.getnbTuples();
        this.tampon.viderTampon();
        this.compteur_blocs = 0;
        this.compteur_next = 0;
        this.compteur_tuples = 0;
        try {
            this.in = new DataInputStream(
                    new BufferedInputStream(new FileInputStream(this.r.getName())));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }



    @Override
    public void close() {
        if (this.in != null) {
            try {
                this.in.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            this.in = null;
        }
    }


    public int getCompteur_blocs(){
        return this.compteur_blocs;
    }

    public int getCompteur_next(){
        return this.compteur_next;
    }

    public int getCompteur_tuples(){
        return this.compteur_tuples;
    }

    @Override
    public String toString() {
        return "FullScanDisque(" + this.r.getName() + ")";
    }

}
