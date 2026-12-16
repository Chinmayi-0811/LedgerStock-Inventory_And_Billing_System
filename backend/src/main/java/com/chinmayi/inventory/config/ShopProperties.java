package com.chinmayi.inventory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Holds business/store metadata used on PDF invoices, configured via environment variables.
 */
@Component
@ConfigurationProperties(prefix = "app.shop")
public class ShopProperties {

    private String name = "LedgerStock Retail Supply";
    private String address = "42 Market Street, Suite 200";
    private String phone = "+1 (555) 014-8820";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
