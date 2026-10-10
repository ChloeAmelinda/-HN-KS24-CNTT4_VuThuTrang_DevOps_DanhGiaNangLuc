package vn.rikkei.shoplite;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {

    private final ProductRepository productRepository;
    private final String version;

    public ProductController(ProductRepository productRepository,
                             @Value("${app.version}") String version) {
        this.productRepository = productRepository;
        this.version = version;
    }

    /** Phiên bản ứng dụng, lấy từ biến môi trường APP_VERSION (mặc định "dev"). */
    @GetMapping("/api/version")
    public Map<String, String> version() {
        return Map.of("version", version);
    }

    @GetMapping("/api/products")
    public List<Product> list() {
        return productRepository.findAll();
    }

    @PostMapping("/api/products")
    public ResponseEntity<Product> create(@Valid @RequestBody ProductRequest req) {
        Product p = new Product();
        p.setName(req.name());
        p.setPrice(req.price());
        return ResponseEntity.status(HttpStatus.CREATED).body(productRepository.save(p));
    }
}
