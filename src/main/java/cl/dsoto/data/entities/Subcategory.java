package cl.dsoto.data.entities;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table
public class Subcategory implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    String name;

    String description;

    @Builder.Default
    boolean active = true;

    @ManyToOne(cascade = CascadeType.MERGE)
    private Category category;

    @JsonCreator
    public static Subcategory fromName(String name) {
        return Subcategory.builder()
                .name(name)
                .build();
    }

    @JsonValue
    public String toJson() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
