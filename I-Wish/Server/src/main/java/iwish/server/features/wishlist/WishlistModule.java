package iwish.server.features.wishlist;

import iwish.common.protocol.MessageType;
import iwish.server.core.db.TransactionConnection;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.features.contribution.api.RefundApi;
import iwish.server.features.friends.api.FriendsApi;
import iwish.server.features.wishlist.api.WishlistApi;
import iwish.server.features.wishlist.application.AddWishItemUseCase;
import iwish.server.features.wishlist.application.ClearWishlistUseCase;
import iwish.server.features.wishlist.application.DeleteWishItemUseCase;
import iwish.server.features.wishlist.application.ListCatalogUseCase;
import iwish.server.features.wishlist.application.ListFriendWishlistUseCase;
import iwish.server.features.wishlist.application.ListMyWishlistUseCase;
import iwish.server.features.wishlist.application.UpdateWishItemUseCase;
import iwish.server.features.wishlist.application.WishlistApiImpl;
import iwish.server.features.wishlist.data.JdbcCatalogRepository;
import iwish.server.features.wishlist.data.JdbcWishItemRepository;
import iwish.server.features.wishlist.domain.CatalogRepository;
import iwish.server.features.wishlist.domain.WishItemRepository;
import iwish.server.features.wishlist.handler.AddWishItemHandler;
import iwish.server.features.wishlist.handler.ClearWishlistHandler;
import iwish.server.features.wishlist.handler.DeleteWishItemHandler;
import iwish.server.features.wishlist.handler.ListCatalogHandler;
import iwish.server.features.wishlist.handler.ListFriendWishlistHandler;
import iwish.server.features.wishlist.handler.ListMyWishlistHandler;
import iwish.server.features.wishlist.handler.UpdateWishItemHandler;
import java.util.Objects;

public class WishlistModule {
    private final WishlistApi api;
    private final ListCatalogUseCase listCatalog;
    private final ListMyWishlistUseCase listMyWishlist;
    private final AddWishItemUseCase addWishItem;
    private final UpdateWishItemUseCase updateWishItem;
    private final DeleteWishItemUseCase deleteWishItem;
    private final ClearWishlistUseCase clearWishlist;
    private final ListFriendWishlistUseCase listFriendWishlist;

    public WishlistModule(TransactionRunner tx, FriendsApi friendsApi, RefundApi refunds) {
        Objects.requireNonNull(tx, "tx");
        Objects.requireNonNull(friendsApi, "friendsApi");
        Objects.requireNonNull(refunds, "refunds");

        TransactionConnection connections = new TransactionConnection(tx);
        CatalogRepository catalogRepository = new JdbcCatalogRepository(connections);
        WishItemRepository wishItemRepository = new JdbcWishItemRepository(connections);

        this.api = new WishlistApiImpl(tx, wishItemRepository);
        this.listCatalog = new ListCatalogUseCase(tx, catalogRepository);
        this.listMyWishlist = new ListMyWishlistUseCase(tx, wishItemRepository);
        this.addWishItem = new AddWishItemUseCase(tx, catalogRepository, wishItemRepository);
        this.updateWishItem = new UpdateWishItemUseCase(tx, wishItemRepository);
        this.deleteWishItem = new DeleteWishItemUseCase(tx, wishItemRepository, refunds);
        this.clearWishlist = new ClearWishlistUseCase(tx, wishItemRepository, refunds);
        this.listFriendWishlist = new ListFriendWishlistUseCase(tx, friendsApi::areFriends, wishItemRepository);
    }

    public WishlistApi getApi() {
        return api;
    }

    public void register(RequestDispatcher dispatcher) {
        Objects.requireNonNull(dispatcher, "dispatcher");
        dispatcher.register(MessageType.WISHLIST_LIST_CATALOG, new ListCatalogHandler(listCatalog));
        dispatcher.register(MessageType.WISHLIST_LIST_MINE, new ListMyWishlistHandler(listMyWishlist));
        dispatcher.register(MessageType.WISHLIST_ADD_ITEM, new AddWishItemHandler(addWishItem));
        dispatcher.register(MessageType.WISHLIST_UPDATE_ITEM, new UpdateWishItemHandler(updateWishItem));
        dispatcher.register(MessageType.WISHLIST_DELETE_ITEM, new DeleteWishItemHandler(deleteWishItem));
        dispatcher.register(MessageType.WISHLIST_CLEAR, new ClearWishlistHandler(clearWishlist));
        dispatcher.register(MessageType.WISHLIST_LIST_FRIEND, new ListFriendWishlistHandler(listFriendWishlist));
    }
}
