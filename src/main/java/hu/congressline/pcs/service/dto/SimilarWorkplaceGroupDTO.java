package hu.congressline.pcs.service.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import hu.congressline.pcs.domain.Workplace;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A group of workplaces of a congress whose names are similar, so they are probably the same workplace and may need merging.
 */
@NoArgsConstructor
@Data
public class SimilarWorkplaceGroupDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<Long> ids;
    private List<String> names;

    public SimilarWorkplaceGroupDTO(List<Workplace> workplaces) {
        this.ids = workplaces.stream().map(Workplace::getId).toList();
        this.names = workplaces.stream().map(Workplace::getName).toList();
    }
}
