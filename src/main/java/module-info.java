module cm.odigital.dexterwhatsapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    opens cm.odigital.dexterwhatsapp to javafx.fxml;
    exports cm.odigital.dexterwhatsapp;
}