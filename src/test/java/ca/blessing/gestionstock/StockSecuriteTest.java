package ca.blessing.gestionstock;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class StockSecuriteTest {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private StockService stockService;

    private MockMvc api;

    @BeforeEach
    void preparerApi() {
        api = MockMvcBuilders.webAppContextSetup(contexte)
                .apply(springSecurity())
                .build();
    }

    @Test
    void refuserConsultationSansAuthentification() throws Exception {
        api.perform(get("/api/stocks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "montreal", authorities = "STOCK_MONTREAL")
    void autoriserRetraitDuCompteMontrealAMontreal() throws Exception {
        api.perform(post("/api/stocks/sorties")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codeProduit": "LUN-001",
                                  "succursale": "Montréal",
                                  "quantite": 3
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantite").value(9));

        assertEquals(
                List.of(
                        new StockService.LigneStock("LUN-001", "Laval", 5),
                        new StockService.LigneStock("LUN-001", "Montréal", 9)
                ),
                stockService.consulterStocks()
        );
    }

    @Test
    @WithMockUser(username = "laval", authorities = "STOCK_LAVAL")
    void autoriserRetraitDuCompteLavalALaval() throws Exception {
        api.perform(post("/api/stocks/sorties")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codeProduit": "LUN-001",
                                  "succursale": "Laval",
                                  "quantite": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantite").value(4));

        assertEquals(
                List.of(
                        new StockService.LigneStock("LUN-001", "Laval", 4),
                        new StockService.LigneStock("LUN-001", "Montréal", 12)
                ),
                stockService.consulterStocks()
        );
    }

    @Test
    @WithMockUser(username = "montreal", authorities = "STOCK_MONTREAL")
    void refuserRetraitDuCompteMontrealALaval() throws Exception {
        List<StockService.LigneStock> stocksAvant =
                stockService.consulterStocks();

        api.perform(post("/api/stocks/sorties")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codeProduit": "LUN-001",
                                  "succursale": "Laval",
                                  "quantite": 1
                                }
                                """))
                .andExpect(status().isForbidden());

        assertEquals(stocksAvant, stockService.consulterStocks());
    }

    @Test
    @WithMockUser(username = "laval", authorities = "STOCK_LAVAL")
    void refuserRetraitDuCompteLavalAMontreal() throws Exception {
        List<StockService.LigneStock> stocksAvant =
                stockService.consulterStocks();

        api.perform(post("/api/stocks/sorties")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codeProduit": "LUN-001",
                                  "succursale": "Montréal",
                                  "quantite": 1
                                }
                                """))
                .andExpect(status().isForbidden());

        assertEquals(stocksAvant, stockService.consulterStocks());
    }

    @Test
    @WithMockUser(username = "montreal", authorities = "STOCK_MONTREAL")
    void refuserRetraitSansJetonCsrf() throws Exception {
        List<StockService.LigneStock> stocksAvant =
                stockService.consulterStocks();

        api.perform(post("/api/stocks/sorties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codeProduit": "LUN-001",
                                  "succursale": "Montréal",
                                  "quantite": 1
                                }
                                """))
                .andExpect(status().isForbidden());

        assertEquals(stocksAvant, stockService.consulterStocks());
    }
}