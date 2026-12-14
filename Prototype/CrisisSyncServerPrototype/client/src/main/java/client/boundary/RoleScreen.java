package client.boundary;

// Base class of every role screen (dispatcher, logistics officer, field commander...),
// as in the class diagram.
public abstract class RoleScreen extends BaseScreen {

    // Logs the user out by closing the role screen. Closing the last window ends the
    // client application, and ClientApplicationLauncher.stop() disconnects from the server.
    // The prototype has no logout button (closing the window does the same);
    // the full system will add one to every role screen.
    public void onLogoutClicked() {
        closeScreen();
    }
}