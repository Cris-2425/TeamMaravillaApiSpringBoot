package com.teammaravilla.api.favorite;

import com.teammaravilla.api.auth.JwtTestSupport;
import com.teammaravilla.api.user.User;
import com.teammaravilla.api.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FavoriteConcurrencyTests extends JwtTestSupport {
    @Autowired FavoriteService service;
    @Autowired FavoriteRepository favorites;
    @Autowired UserRepository users;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void concurrentPutCreatesOnlyOneRelation() throws Exception {
        var transaction = new TransactionTemplate(transactionManager);
        String name = "c" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        // Las dos conexiones necesitan una fixture confirmada; se limpia únicamente este usuario.
        UUID id = transaction.execute(status -> users.saveAndFlush(new User(name, name + "@example.com",
                "$2a$10$9N8N35BVs5TLqGL3pspAte5OWWA2a2aZIs.EGp7At7txYakFERMue")).getId());
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var ready = new CountDownLatch(2);
            var tasks = List.of(1, 2).stream().map(ignored -> executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
                service.put(id, 1);
                return true;
            })).toList();
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (var task : tasks) assertThat(task.get(20, TimeUnit.SECONDS)).isTrue();
            assertThat(favorites.findRecipeIds(id)).containsExactly(1);
        } finally {
            transaction.executeWithoutResult(status -> {
                favorites.delete(id, 1);
                users.deleteById(id);
            });
        }
    }
}
