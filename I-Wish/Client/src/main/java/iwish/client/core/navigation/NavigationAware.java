package iwish.client.core.navigation;

public interface NavigationAware<T> {

    void onNavigated(T args);
}
