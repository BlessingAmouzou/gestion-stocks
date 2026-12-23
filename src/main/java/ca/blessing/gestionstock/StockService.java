package ca.blessing.gestionstock;

import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StockService {
    private final JdbcClient jdbc;

    public StockService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<LigneStock> consulterStocks(){
        return jdbc.sql("""
                SELECT code_produit, succursale, quantite
                FROM stocks
                ORDER BY succursale, code_produit
                """)
                .query(LigneStock.class).list();
    }

    @Transactional
    public LigneStock retirerStock(String codeProduit, String succursale, int quantite){
        if (quantite <= 0 ){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La quantité doit être positive. ");
        }
        LigneStock stock = jdbc.sql("""
                SELECT code_produit, succursale, quantite
                FROM stocks
                WHERE LOWER(code_produit) = LOWER(?)
                    AND LOWER(succursale) = LOWER(?)
                FOR UPDATE
                """)
                .param(codeProduit).param(succursale)
                .query(LigneStock.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Produit ou succursale introuvable."));


        if(quantite > stock.quantite()){
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stock insuffisant.");
        }

        int quantiteRestante = stock.quantite() - quantite;

        jdbc.sql("""
                UPDATE stocks
                SET quantite = ?
                WHERE code_produit = ? AND succursale = ?
                """
        )
                .param(quantiteRestante)
                .param(stock.codeProduit())
                .param(stock.succursale())
                .update();

        return  new LigneStock(stock.codeProduit(), stock.succursale(), quantiteRestante);
    }


    public record LigneStock(String codeProduit, String succursale, int quantite ) {

    }

}
