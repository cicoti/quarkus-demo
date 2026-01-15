package br.com.exemplo.product.service;

import br.com.exemplo.product.cache.ProductCache;
import br.com.exemplo.product.model.Product;
import br.com.exemplo.product.repository.ProductRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.bson.types.ObjectId;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ProductService {

    private static final Logger LOG = Logger.getLogger(ProductService.class);

    @Inject
    ProductRepository repository;

    @Inject
    ProductCache cache;

    // =========================
    // LIST (cache first)
    // =========================
    public List<Product> findAll() {

        Optional<List<Product>> cached = cache.getAll();
        if (cached.isPresent()) {
            LOG.info("CACHE HIT products list (Redis)");
            return cached.get();
        }

        LOG.info("CACHE MISS products list -> MongoDB");

        List<Product> fromDb = repository.listAll();
        cache.putAll(fromDb);

        return fromDb;
    }

    // =========================
    // GET BY ID (cache first)
    // =========================
    public Optional<Product> findById(ObjectId id) {

        Optional<Product> cached = cache.get(id);
        if (cached.isPresent()) {
            LOG.infof("CACHE HIT product id=%s (Redis)", id.toHexString());
            return cached;
        }

        LOG.infof("CACHE MISS product id=%s -> MongoDB", id.toHexString());

        Product fromDb = repository.findById(id);

        if (fromDb != null) {
            cache.put(fromDb);
            return Optional.of(fromDb);
        }

        return Optional.empty();
    }


    // =========================
    // CREATE
    // =========================
    public Product create(Product product) {

        repository.persist(product);

        cache.put(product);
        cache.evictAll(); // invalida cache da lista

        LOG.infof("Product created id=%s", product.getId().toHexString());

        return product;
    }

    // =========================
    // UPDATE
    // =========================
    public Optional<Product> update(ObjectId id, Product product) {

        Product existing = repository.findById(id);
        if (existing == null) {
            return Optional.empty();
        }

        product.setId(id);
        repository.update(product);

        cache.put(product);
        cache.evictAll();

        LOG.infof("Product updated id=%s", id.toHexString());

        return Optional.of(product);
    }


    // =========================
    // DELETE
    // =========================
    public boolean delete(ObjectId id) {

        boolean deleted = repository.deleteById(id);
        if (deleted) {
            cache.evict(id);
            cache.evictAll();

            LOG.infof("Product deleted id=%s", id.toHexString());
        }

        return deleted;
    }
}
