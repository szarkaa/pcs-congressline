package hu.congressline.pcs.web.rest.vm;

import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.VatRateType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class VatInfoVM {
    private Long id;

    @NotNull
    @Size(min = 3, max = 128)
    private String name;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer vat;

    @Size(max = 20)
    private String szj;

    @NotNull
    private ChargeableItemType chargeableItemType;

    @NotNull
    private VatRateType vatRateType;

    @Size(max = 200)
    private String vatExceptionReason;

    private Long congressId;

    public String toString() {
        return "VatInfoVM{" + "id=" + id + "}";
    }
}
