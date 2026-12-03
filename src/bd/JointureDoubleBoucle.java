package bd;

public class JointureDoubleBoucle implements Operateur{
	
	private Operateur opg;
	private Operateur opd;
	private int cg;
	private int cd;
	private Tuple droit;
	private Tuple gauche;
	public JointureDoubleBoucle(Operateur opGauche,
			Operateur opDroite,
			int colonneGauche,
			int colonneDroite) {
		this.opg = opGauche;
		this.opd = opDroite;
		this.cg = colonneGauche;
		this.cd = colonneDroite;
		this.droit = null;
		this.gauche = null;
						
	}
	

	@Override
	public Tuple next() {
		
		
		if(droit == null){
			if(gauche != null){
				this.opd.open();
			}
			gauche = this.opg.next();
		}
		
		if(gauche != null) {
				
			while((droit = this.opd.next()) != null){
				int i = 0;
				if(gauche.att[cg] == droit.att[cd]){

					Tuple res = new Tuple(gauche.att.length + droit.att.length);
					while(i<gauche.att.length){
						res.att[i] = gauche.att[i];
							i++;
					}
							
					int j = 0 ;
							
					while(i<gauche.att.length + droit.att.length){
						res.att[i] = droit.att[j];
						i++;
						j++;
					}
					return res;
				}
			}
			opd.close();
		}
		return null;
	}
	


	@Override
	public void open() {
		this.opd.open();
		this.opg.open();
		// this.opd.open();
		
		
	}

	@Override
	public void close() {
		opd.close();
		opg.close();
		// TODO Auto-generated method stub
		
	}

}
