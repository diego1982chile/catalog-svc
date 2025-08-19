package cl.dsoto.data.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table
public class Price implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    BigDecimal total;

    BigDecimal subtotal;

    BigDecimal tax;

    boolean valid;

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
        this.total = this.subtotal.add(Objects.requireNonNullElse(this.tax, BigDecimal.ZERO));
    }

    public void setTax(BigDecimal tax) {
        this.tax = tax;
        this.total = this.subtotal.add(Objects.requireNonNullElse(this.tax, BigDecimal.ZERO));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Price price = (Price) o;
        return valid == price.valid &&
                Objects.equals(total, price.total) &&
                Objects.equals(subtotal, price.subtotal) &&
                Objects.equals(tax, price.tax);
    }

    @Override
    public int hashCode() {
        return Objects.hash(total, subtotal, tax, valid);
    }
}
