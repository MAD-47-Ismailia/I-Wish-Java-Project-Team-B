package iwish.common.contribution;

import java.io.Serializable;
import java.math.BigDecimal;

public record ContributeRequest(int wishItemId, BigDecimal amount) implements Serializable {
}
