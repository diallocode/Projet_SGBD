package bd;

import java.io.FileNotFoundException;
import java.io.IOException;

public class Projection implements Operateur{

    private Operateur sources;
    private int []position;

    public Projection(Operateur sources, int []pos_1){
        this.sources = sources;
        this.position = pos_1;
       
    }
    

    @Override
    public void open() throws FileNotFoundException {
        this.sources.open();
    }


    @Override
    public Tuple next() throws IOException {
        Tuple t = this.sources.next();
        if(t !=null) {
            int i = 0;
            int size = this.position.length;
            Tuple res = new Tuple(size);
            while(i < size){
                res.att[i] = t.att[this.position[i]];
                i++;
            }
            return res;
        }
        return null;       
    }



    @Override
    public void close() {
        this.sources.close();
    }


    public String toString() {
		return "Projection("+this.sources.toString()+")";
	}
    
}
