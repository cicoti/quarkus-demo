package br.com.exemplo.product.cache;

import br.com.exemplo.product.model.Product;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.redis.client.RedisClient;
import io.vertx.redis.client.Response;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ProductCache {

    private static final String KEY_PREFIX = "product:";
    private static final String LIST_KEY = "products:all";

    @Inject
    RedisClient redis;

    @Inject
    ObjectMapper objectMapper;

    public Optional<Product> get(ObjectId id) {
        String key = key(id);
        Response data = redis.hgetall(key);

        if (data == null || data.size() == 0) {
            return Optional.empty();
        }

        Product p = new Product();
        p.setId(new ObjectId(data.get("id").toString()));
        p.setNome(data.get("nome").toString());
        p.setPreco(new BigDecimal(data.get("preco").toString()));

        return Optional.of(p);
    }

    public void put(Product product) {
        String key = key(product.getId());

        redis.hset(List.of(
                key,
                "id", product.getId().toString(),
                "nome", product.getNome(),
                "preco", product.getPreco().toString()
        ));
    }

    public void evict(ObjectId id) {
        redis.del(List.of(key(id)));
    }

    public Optional<List<Product>> getAll() {
        Response data = redis.get(LIST_KEY);
        if (data == null) return Optional.empty();

        try {
            return Optional.of(
                objectMapper.readValue(
                    data.toString(),
                    new com.fasterxml.jackson.core.type.TypeReference<List<Product>>() {}
                )
            );
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public void putAll(List<Product> products) {
        try {
            String json = objectMapper.writeValueAsString(products);
            redis.set(List.of(LIST_KEY, json));
        } catch (Exception ignored) {
        }
    }

    public void evictAll() {
        redis.del(List.of(LIST_KEY));
    }

    private String key(ObjectId id) {
        return KEY_PREFIX + id.toHexString();
    }
}
