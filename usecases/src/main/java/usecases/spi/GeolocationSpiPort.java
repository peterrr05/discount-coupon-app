package usecases.spi;

import core.model.Country;
import core.model.IpAddress;

public interface GeolocationSpiPort {

    Country resolveCountry(IpAddress ip);
}
