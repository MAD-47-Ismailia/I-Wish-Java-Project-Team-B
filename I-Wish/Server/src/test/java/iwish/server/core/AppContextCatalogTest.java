package iwish.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.server.ServerConfig;
import iwish.server.features.wishlist.application.ManageCatalogUseCase;
import iwish.server.features.wishlist.domain.CatalogRepository.CategoryRow;
import iwish.server.features.wishlist.domain.CatalogRepository.ProductRow;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppContextCatalogTest {

    @TempDir
    Path tempDir;

    @Test
    void appContext_wiresManageCatalogWithTransactionsAndDerbySeedData() {
        AppContext context = new AppContext(new ServerConfig(0, tempDir));
        context.initialize();
        try {
            ManageCatalogUseCase catalog = context.getManageCatalogUseCase();
            List<CategoryRow> categories = catalog.listCategories();
            assertFalse(categories.isEmpty(), "Seeded categories should be loaded");

            List<ProductRow> initialProducts = catalog.listAll();
            assertFalse(initialProducts.isEmpty(), "Seeded catalog products should be loaded");

            int categoryId = categories.get(0).categoryId();
            int createdId = catalog.addProduct(
                    categoryId,
                    "Mechanical Keyboard",
                    "Compact wireless keyboard",
                    new BigDecimal("2499.00"),
                    "images/keyboard.png",
                    "ADMIN",
                    "kb-test-1",
                    true);

            List<ProductRow> afterAdd = catalog.listAll();
            assertEquals(initialProducts.size() + 1, afterAdd.size());

            catalog.updateProduct(
                    createdId,
                    categoryId,
                    "Mechanical Keyboard Pro",
                    "Hot-swappable wireless keyboard",
                    new BigDecimal("2799.50"),
                    "images/keyboard-pro.png",
                    "ADMIN",
                    "kb-test-1");
            catalog.setActive(createdId, false);

            ProductRow updated = catalog.listAll().stream()
                    .filter(row -> row.productId() == createdId)
                    .findFirst()
                    .orElseThrow();
            assertEquals("Mechanical Keyboard Pro", updated.name());
            assertEquals(new BigDecimal("2799.50"), updated.price());
            assertFalse(updated.active());
        } finally {
            context.shutdown();
        }
    }

    @Test
    void catalogUiResourcesAndControllerClassExistOnClasspath() throws ClassNotFoundException {
        assertNotNull(AppContextCatalogTest.class.getResource("/iwish/server/core/ui/CatalogAdminView.fxml"));
        assertNotNull(AppContextCatalogTest.class.getResource("/iwish/server/core/ui/ServerDashboardView.fxml"));
        assertNotNull(AppContextCatalogTest.class.getResource("/iwish/server/styles/theme.css"));

        Class<?> controllerClass = Class.forName("iwish.server.core.ui.CatalogAdminController");
        assertTrue(controllerClass.getPackageName().equals("iwish.server.core.ui"));
    }

    @Test
    void appContext_registersVideoHandlersInDispatcher() {
        AppContext context = new AppContext(new ServerConfig(0, tempDir));
        context.initialize();
        try {
            MessageType[] videoTypes = {
                MessageType.VIDEO_START,
                MessageType.VIDEO_CHUNK,
                MessageType.VIDEO_FINISH,
                MessageType.VIDEO_DOWNLOAD
            };
            for (MessageType type : videoTypes) {
                assertEquals(ErrorCode.NOT_AUTHENTICATED,
                        context.getRequestDispatcher().dispatch(Request.of(type), null).getError());
            }
        } finally {
            context.shutdown();
        }
    }
}
