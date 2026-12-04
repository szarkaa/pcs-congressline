package hu.congressline.pcs.service.dto;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ProviderHealthDTO implements Serializable {

    private String provider;
    private boolean healthy;
}
