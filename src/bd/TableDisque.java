package bd;

import java.io.*;

public class TableDisque {
     private int nbAtt;
     private String name;
    
    public TableDisque(String name,int nbAtt) throws FileNotFoundException {
        this.name = name;
        this.nbAtt = nbAtt;
			
	}

    public void randomize(int nbTuples){
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(this.name)))) {
            for (int i = 0; i < nbTuples; i++) {
                Tuple t = new Tuple(this.nbAtt);
                for (int j = 0; j < this.nbAtt; j++) {
                    t.att[j] = (int) (Math.random() * 10);
                    out.writeInt(t.att[j]);
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

}
