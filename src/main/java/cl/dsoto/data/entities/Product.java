package cl.dsoto.data.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table
public class Product implements Serializable {

    @Id
    String sku;

    String name;

    String description;

    boolean active;

    @ManyToOne(cascade = CascadeType.MERGE)
    private Category category;

    @ManyToOne(cascade = CascadeType.MERGE)
    private Subcategory subcategory;

    @Builder.Default
    @OneToMany(fetch = FetchType.EAGER, cascade = {CascadeType.ALL}, orphanRemoval = true)
    private List<Price> prices = new ArrayList<>();

    @Builder.Default
    @OneToMany(fetch = FetchType.EAGER, cascade = {CascadeType.ALL}, orphanRemoval = true)
    private List<Thumbnail> thumbnails = new ArrayList<>();

    public void setPrices(List<Price> prices) {
        this.prices.clear();  // Vacía la colección original
        if (prices != null) {
            this.prices.addAll(prices);  // Agrega todos los elementos de la nueva lista
        }
    }

    public void setThumbnails(List<Thumbnail> thumbnails) {
        this.thumbnails.clear();  // Vacía la colección original
        if (thumbnails != null) {
            this.thumbnails.addAll(thumbnails);  // Agrega todos los elementos de la nueva lista
        }
    }

    @Override
    public String toString() {
        return "Product{" +
                "code='" + sku + '\'' +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", active=" + active +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product)) return false;
        Product product = (Product) o;
        return sku != null && sku.equals(product.sku);
    }

    @Override
    public int hashCode() {
        return sku != null ? sku.hashCode() : 0;
    }
}
