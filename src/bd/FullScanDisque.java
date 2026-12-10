package bd;

import java.io.*;

public class FullScanDisque implements Operateur{
    private TableDisque r;
    private int position;
    private int nbTuples;
    private DataInputStream in;


    public FullScanDisque(TableDisque _r){
        this.r = _r;

    }

    @Override
    public Tuple next() throws IOException {
            if(this.position < this.nbTuples)
            {
                Tuple t = new Tuple(r.getnbAtt());
                int i = 0;
                while (i < r.getnbAtt()) {
                    t.att[i] = this.in.readInt();
                    i++;
                }
                this.position++;
                return t;
            }
        return null;
    }



    @Override
    public void open() throws FileNotFoundException {
        this.position = 0;
        this.nbTuples = this.r.getnbTuples();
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


    @Override
    public String toString() {
        return "FullScanDisque(" + this.r.getName() + ")";
    }

}
