package ca.blessing.gestionstock;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
public class StockServiceTest {
    @Autowired
    private StockService service;

    @Test
    void retirerTroisMonturesModifieSeulementLesStockDeMontreal(){

        StockService.LigneStock resultat =
                service.retirerStock("LUN-001", "Montréal", 3);

        assertEquals(9, resultat.quantite());
        assertEquals(
                List.of(
                        new StockService.LigneStock("LUN-001", "Laval", 5),
                        new StockService.LigneStock("LUN-001", "Montréal", 9)
                ),
                service.consulterStocks()
        );
    }

    @Test
    void refuserUneSortiePourStockInsuffisantConserveLesQuanties(){

        service.retirerStock("LUN-001", "Montréal", 3);
        List<StockService.LigneStock> stocksAvant = service.consulterStocks();

        ResponseStatusException erreur = assertThrows(ResponseStatusException.class, () -> service.retirerStock(
                "LUN-001", "Montréal", 10));

        assertEquals(HttpStatus.CONFLICT, erreur.getStatusCode());
        assertEquals(stocksAvant, service.consulterStocks());
    }
}
