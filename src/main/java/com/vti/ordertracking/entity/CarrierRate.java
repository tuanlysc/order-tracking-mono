package com.vti.ordertracking.entity;

import com.vti.ordertracking.entity.base.BaseEntity;
import com.vti.ordertracking.enums.Region;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "carrier_rates")
@SQLDelete(sql = "UPDATE carrier_rates SET deleted = true, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class CarrierRate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "carrier_id", nullable = false)
    private Carrier carrier;

    @Enumerated(EnumType.STRING)
    @Column(name = "region", nullable = false, length = 20)
    private Region region;

    /** Phí cơ bản cho base_weight_gram đầu tiên. */
    @Column(name = "base_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseFee;

    @Builder.Default
    @Column(name = "base_weight_gram", nullable = false)
    private int baseWeightGram = 500;

    /** Phụ phí cho mỗi bước extra_step_gram vượt mức cơ bản. */
    @Builder.Default
    @Column(name = "extra_fee_per_step", nullable = false, precision = 15, scale = 2)
    private BigDecimal extraFeePerStep = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "extra_step_gram", nullable = false)
    private int extraStepGram = 500;

    @Column(name = "min_delivery_days", nullable = false)
    private int minDeliveryDays;

    @Column(name = "max_delivery_days", nullable = false)
    private int maxDeliveryDays;

    /** Phí ship theo trọng lượng: phí cơ bản + số bước vượt mức (làm tròn lên) x phụ phí mỗi bước. */
    public BigDecimal calculateFee(int weightGram) {
        if (weightGram <= baseWeightGram || extraStepGram <= 0) {
            return baseFee;
        }
        int extraSteps = (weightGram - baseWeightGram + extraStepGram - 1) / extraStepGram;
        return baseFee.add(extraFeePerStep.multiply(BigDecimal.valueOf(extraSteps)));
    }

    /** Ngày giao dự kiến: lấy mốc muộn nhất của khoảng thời gian cam kết. */
    public LocalDate estimateDeliveryDate(LocalDate from) {
        return from.plusDays(maxDeliveryDays);
    }
}
