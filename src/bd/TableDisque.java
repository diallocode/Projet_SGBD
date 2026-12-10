package bd;

import java.io.*;

public class TableDisque {
     private int nbAtt;
     private String name;
     private int nbTuples;
    
    public TableDisque(String name,int nbAtt) throws FileNotFoundException {
        this.name = name;
        this.nbAtt = nbAtt;
        this.nbTuples = 0;

	}

    public void randomize(int nbTuples){
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(this.name)))) {
            
            for (int i = 0; i < nbTuples; i++) {
                Tuple t = new Tuple(this.nbAtt);
                for (int j = 0; j < this.nbAtt; j++) {
                    t.att[j] = (int) (Math.random() * 10);
                    out.writeInt(t.att[j]);
                }
                this.nbTuples++;
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    public int getnbAtt(){
        return this.nbAtt;
        }
    
    public String getName(){
        return this.name;
        }

    public int getnbTuples(){
        return this.nbTuples;
    }
}
