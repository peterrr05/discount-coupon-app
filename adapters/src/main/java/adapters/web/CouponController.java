package adapters.web;

import adapters.web.dto.CreateCouponRequest;
import adapters.web.dto.CreateCouponResponse;
import adapters.web.dto.RedeemCouponRequest;
import adapters.web.dto.RedeemCouponResponse;
import adapters.web.filter.ClientIpResolver;
import adapters.web.mapper.CouponWebMapper;
import core.model.Coupon;
import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import usecases.api.CreateCouponApiPort;
import usecases.api.CreateCouponCommand;
import usecases.api.RedeemCouponApiPort;
import usecases.api.RedeemCouponCommand;
import usecases.api.RedeemCouponResult;

@RestController
@RequestMapping("/api/v1/coupons")
@Tag(name = "Coupons", description = "Coupon creation and redemption")
public class CouponController {

    private final CreateCouponApiPort createCouponApiPort;
    private final RedeemCouponApiPort redeemCouponApiPort;
    private final CouponWebMapper webMapper;
    private final ClientIpResolver clientIpResolver;
    private final MeterRegistry meterRegistry;

    public CouponController(CreateCouponApiPort createCouponApiPort,
                            RedeemCouponApiPort redeemCouponApiPort,
                            CouponWebMapper webMapper,
                            ClientIpResolver clientIpResolver,
                            MeterRegistry meterRegistry) {
        this.createCouponApiPort = createCouponApiPort;
        this.redeemCouponApiPort = redeemCouponApiPort;
        this.webMapper = webMapper;
        this.clientIpResolver = clientIpResolver;
        this.meterRegistry = meterRegistry;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new discount coupon")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Coupon created"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "409", description = "Duplicate coupon code")
    })
    public CreateCouponResponse createCoupon(@Valid @RequestBody CreateCouponRequest request) {
        Coupon coupon = createCouponApiPort.create(
            new CreateCouponCommand(request.code(), request.maxUses(), request.country()));
        meterRegistry.counter("coupon.created.total").increment();
        return webMapper.toCreateResponse(coupon);
    }

    @PostMapping("/{code}/redemptions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Redeem a coupon for the given user")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Coupon redeemed"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "403", description = "Country not allowed"),
        @ApiResponse(responseCode = "404", description = "Coupon not found"),
        @ApiResponse(responseCode = "409", description = "Coupon exhausted or already redeemed"),
        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
        @ApiResponse(responseCode = "503", description = "Geolocation service unavailable")
    })
    public RedeemCouponResponse redeemCoupon(@PathVariable("code") String code,
                                             @Valid @RequestBody RedeemCouponRequest request,
                                             HttpServletRequest httpRequest) {
        String callerIp = clientIpResolver.resolve(httpRequest);
        RedeemCouponResult result = redeemCouponApiPort.redeem(
            new RedeemCouponCommand(code, request.userId(), callerIp));
        meterRegistry.counter("coupon.redemptions.total", "outcome", "success").increment();
        return webMapper.toRedeemResponse(result);
    }
}
