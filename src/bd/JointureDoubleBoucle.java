package bd;

import java.io.FileNotFoundException;
import java.io.IOException;

public class JointureDoubleBoucle implements Operateur {

	private Operateur opg;
	private Operateur opd;
	private int cg;
	private int cd;
	private Tuple gauche; 

	public JointureDoubleBoucle(Operateur opGauche,
			Operateur opDroite,
			int colonneGauche,
			int colonneDroite) {
		this.opg = opGauche;
		this.opd = opDroite;
		this.cg = colonneGauche;
		this.cd = colonneDroite;
		this.gauche = null;
	}

	@Override
	public Tuple next() throws IOException {
		while (true) {
			
			if (gauche == null) {
				gauche = this.opg.next();
				if (gauche == null) {
					return null; 
				}
				this.opd.open(); 
			}

			
			Tuple droit;
			while ((droit = this.opd.next()) != null) {
				if (gauche.att[cg] == droit.att[cd]) {
					Tuple res = new Tuple(gauche.att.length + droit.att.length);
					int i = 0;
					while (i < gauche.att.length) {
						res.att[i] = gauche.att[i];
						i++;
					}
					int j = 0;
					while (i < gauche.att.length + droit.att.length) {
						res.att[i] = droit.att[j];
						i++;
						j++;
					}
					return res; 
				}
			}

			
			this.opd.close();
			gauche = null;
		}
	}

	@Override
	public void open() throws FileNotFoundException {
		this.opg.open();
		this.gauche = null;
	}

	@Override
	public void close() {
		
		if (gauche != null) {
			this.opd.close();
		}
		this.opg.close();
		this.gauche = null;
	}

	@Override
	public String toString() {
		return "JointureDoubleBoucle(" + opg + ", " + opd + ", ATT" + cg + "=ATT" + cd + ")";
	}
}