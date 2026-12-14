package dev.chetan.categoriser.transaction;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionCategoriser categoriser;

    public TransactionController(TransactionCategoriser categoriser) {
        this.categoriser = categoriser;
    }

    @PostMapping("/categorise")
    public CategoriseResponse categorise(@RequestParam("file") MultipartFile file) throws IOException {
        return categoriser.categorise(CsvParser.parse(file.getInputStream()));
    }
}
