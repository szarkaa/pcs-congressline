package hu.congressline.pcs.service.dto;

import java.io.Serial;
import java.io.Serializable;

import hu.congressline.pcs.domain.BankAccount;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@NoArgsConstructor
@Data
public class BankAccountDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String bankName;
    private String bankAddress;
    private String bankAccount;
    private String swiftCode;
    private CurrencyDTO currency;

    public BankAccountDTO(@NonNull BankAccount bankAccount) {
        this.id = bankAccount.getId();
        this.name = bankAccount.getName();
        this.bankName = bankAccount.getBankName();
        this.bankAddress = bankAccount.getBankAddress();
        this.bankAccount = bankAccount.getBankAccount();
        this.swiftCode = bankAccount.getSwiftCode();
        this.currency = bankAccount.getCurrency() != null ? new CurrencyDTO(bankAccount.getCurrency()) : null;
    }

    @Override
    public String toString() {
        return "BankAccountDTO{" + "id=" + id + "}";
    }

}
