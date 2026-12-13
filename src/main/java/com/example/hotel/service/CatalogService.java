package com.example.hotel.service;
import com.example.hotel.domain.*;
import com.example.hotel.port.Repository;
import java.util.*;
public final class CatalogService {
    private final Repository<Owner> owners;
    private final Repository<Property> properties;
    public CatalogService(Repository<Owner> owners, Repository<Property> properties)
    { this.owners = owners; this.properties = properties; }

    public Owner addOwner(String name)
    {   var owner = new Owner(UUID.randomUUID(), name);
        owners.save(owner); return owner;
    }

    public Property addProperty(UUID owner, String name, String city, String locality, int stars, Set<String> amenities, List<RoomType> rooms) {
        owners.find(owner).orElseThrow(() -> new NoSuchElementException("Owner not found"));
        var property = new Property(UUID.randomUUID(), owner, name, city, locality, stars, amenities, rooms);
        properties.save(property); return property;
    }
}
