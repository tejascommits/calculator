package dev.calscumator;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import java.util.function.Consumer;

final class InternetConnection {
    private final ConnectivityManager manager;
    private final Consumer<Boolean> listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Network observedNetwork;
    private Boolean lastAvailable;
    private boolean started;

    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network network) {
            observedNetwork = network;
        }

        @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) {
            if (network.equals(observedNetwork)) notifyIfChanged(isValidated(capabilities));
        }

        @Override public void onLost(Network network) {
            if (!network.equals(observedNetwork)) return;
            observedNetwork = null;
            notifyIfChanged(false);
        }
    };

    InternetConnection(Context context, Consumer<Boolean> listener) {
        manager = context.getSystemService(ConnectivityManager.class);
        this.listener = listener;
    }

    boolean isAvailable() {
        return isValidated(manager.getNetworkCapabilities(manager.getActiveNetwork()));
    }

    private static boolean isValidated(NetworkCapabilities capabilities) {
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    void start() {
        started = true;
        manager.registerDefaultNetworkCallback(callback, main);
        notifyIfChanged(isAvailable());
    }

    void stop() {
        started = false;
        manager.unregisterNetworkCallback(callback);
        observedNetwork = null;
        lastAvailable = null;
    }

    private void notifyIfChanged(boolean available) {
        if (!started) return;
        if (lastAvailable == null || lastAvailable != available) {
            lastAvailable = available;
            listener.accept(available);
        }
    }
}
