package adapters.persistence.jpa.adapter;

import adapters.persistence.jpa.mapper.CouponPersistenceMapper;
import adapters.persistence.jpa.repository.CouponRedemptionJpaRepository;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.UserId;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import usecases.spi.CouponRedemptionSpiPort;
import usecases.spi.DuplicateRedemptionException;

@Component
public class CouponRedemptionJpaAdapter implements CouponRedemptionSpiPort {

    private final CouponRedemptionJpaRepository repository;
    private final CouponPersistenceMapper mapper;

    public CouponRedemptionJpaAdapter(CouponRedemptionJpaRepository repository,
                                      CouponPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCodeAndUserId(CouponCode code, UserId userId) {
        return repository.existsByCouponCodeAndUserId(code.value(), userId.value());
    }

    @Override
    @Transactional
    public CouponRedemption save(CouponRedemption redemption) {
        try {
            return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(redemption)));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateRedemptionException(
                "Redemption already exists for coupon "
                    + redemption.couponCode().value()
                    + " and user "
                    + redemption.userId().value(),
                ex);
        }
    }
}
