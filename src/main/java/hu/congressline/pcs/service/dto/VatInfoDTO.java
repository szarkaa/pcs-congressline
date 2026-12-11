package hu.congressline.pcs.service.dto;

import java.util.Objects;

import hu.congressline.pcs.domain.VatInfo;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.VatRateType;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class VatInfoDTO {
    private Long id;
    private String name;
    private Integer vat;
    private String szj;
    private ChargeableItemType chargeableItemType;
    private VatRateType vatRateType;
    private String vatExceptionReason;
    private Long congressId;

    public VatInfoDTO(VatInfo vatInfo) {
        this.id = vatInfo.getId();
        this.name = vatInfo.getName();
        this.szj = vatInfo.getSzj();
        this.vat = vatInfo.getVat();
        this.chargeableItemType = vatInfo.getChargeableItemType();
        this.vatRateType = vatInfo.getVatRateType();
        this.vatExceptionReason = vatInfo.getVatExceptionReason();
        // flattened to an id, not a nested Congress object: Congress has its own lazy
        // collections (e.g. bankAccounts) that would blow up Jackson serialization with
        // open-in-view disabled - see VatInfoService for the matching VatInfoVM-side fix
        this.congressId = vatInfo.getCongress() != null ? vatInfo.getCongress().getId() : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        VatInfoDTO that = (VatInfoDTO) o;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }
}
