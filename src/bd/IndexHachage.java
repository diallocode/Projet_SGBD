package bd;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class IndexHachage {
    private int numAtt;
    private TableDisque r;
    private HashMap<Integer, List<Integer>> map;

    public IndexHachage(int numAtt, TableDisque t) {
        this.numAtt = numAtt;
        this.r = t;
        map = new HashMap<>(0);
    }

    public void index() throws IOException {
        map.clear();
        Tuple res = null;
        FullScanDisque tab = new FullScanDisque(r);
        int valeur;
        int pos_tuples = 0;
        tab.open();
        while ((res = tab.next()) != null) {
            valeur = res.att[this.numAtt];
            map.computeIfAbsent(valeur, list -> new ArrayList<>()).add(pos_tuples);
            pos_tuples++;
        }
        tab.close();


    }

    public List<Integer> rechercheParEgalite(int valeur) {
        List<Integer> liste = new ArrayList<>();
        if (map.containsKey(valeur)) {
            liste = map.get(valeur);
            return liste;
        }
        return liste;
    }


    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Integer cle : this.map.keySet()) {
            sb.append(cle).append(" -> ").append(this.map.get(cle)).append("\n");
        }
        return sb.toString();
    }
}