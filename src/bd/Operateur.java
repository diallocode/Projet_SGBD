package bd;

import java.io.FileNotFoundException;
import java.io.IOException;

public interface Operateur {

	public Tuple next() throws IOException;
	public void open() throws FileNotFoundException;
	public void close();
}
