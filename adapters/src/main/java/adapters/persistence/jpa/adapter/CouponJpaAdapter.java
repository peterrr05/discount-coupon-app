package adapters.persistence.jpa.adapter;

import adapters.persistence.jpa.entity.CouponJpaEntity;
import adapters.persistence.jpa.mapper.CouponPersistenceMapper;
import adapters.persistence.jpa.repository.CouponJpaRepository;
import core.model.Coupon;
import core.model.CouponCode;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import usecases.spi.CouponSpiPort;

import java.util.Optional;

@Component
public class CouponJpaAdapter implements CouponSpiPort {

    static final String COUPON_CACHE = "coupon-by-code";

    private final CouponJpaRepository repository;
    private final CouponPersistenceMapper mapper;

    public CouponJpaAdapter(CouponJpaRepository repository, CouponPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = COUPON_CACHE, key = "#code.value()", unless = "#result == null")
    public Optional<Coupon> findByCode(CouponCode code) {
        return repository.findByCode(code.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional
    @CacheEvict(value = COUPON_CACHE, key = "#coupon.code().value()")
    public Coupon save(Coupon coupon) {
        CouponJpaEntity persisted = repository.save(mapper.toEntity(coupon));
        return mapper.toDomain(persisted);
    }

    @Override
    @Transactional
    @CacheEvict(value = COUPON_CACHE, key = "#code.value()")
    public boolean incrementUsesAtomically(CouponCode code) {
        return repository.incrementUsesAtomically(code.value()) == 1;
    }
}
