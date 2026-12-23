package ca.blessing.gestionstock;
import java.util.List;
import ca.blessing.gestionstock.StockService.LigneStock;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;



@RestController
public class StockController {

    private final StockService stockService ;

    public StockController(StockService stockService){
        this.stockService = stockService;
    }

    @GetMapping("/api/stocks")
    public List<LigneStock> consulterStocks(){
        return stockService.consulterStocks();
    }

    @PostMapping("/api/stocks/sorties")
    @PreAuthorize("""
        (hasAuthority('STOCK_MONTREAL')
            and 'Montréal'.equalsIgnoreCase(#p0.succursale()))
        or
        (hasAuthority('STOCK_LAVAL')
            and 'Laval'.equalsIgnoreCase(#p0.succursale()))
        """)
    public LigneStock enregistrerSortie(@RequestBody SortieStock sortie) {
        return stockService.retirerStock(
                sortie.codeProduit(),
                sortie.succursale(),
                sortie.quantite()
        );
    }

    public record SortieStock(String codeProduit, String succursale, int quantite){

    }
    @GetMapping("/api/csrf")
    public CsrfToken obtenirJeton(CsrfToken jeton){
        return jeton;
    }

}
