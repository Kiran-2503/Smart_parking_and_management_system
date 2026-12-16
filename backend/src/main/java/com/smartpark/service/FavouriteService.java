package com.smartpark.service;

import com.smartpark.dto.FavouriteDto;
import com.smartpark.model.Profile;
import com.smartpark.repository.FavouriteRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Business service for customer favourite facilities.
 */
public class FavouriteService {

    private final FavouriteRepository repository;

    public FavouriteService() {
        this(new FavouriteRepository());
    }

    public FavouriteService(FavouriteRepository repository) {
        this.repository = repository;
    }

    public List<FavouriteDto> listFavourites(Profile actor) throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        return repository.listByCustomerId(actor.getId());
    }

    public void addFavourite(Profile actor, UUID facilityId) throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        if (facilityId == null) throw new IllegalArgumentException("Facility ID is required.");
        repository.addFavourite(actor.getId(), facilityId);
    }

    public void removeFavourite(Profile actor, UUID facilityId) throws SQLException {
        if (actor == null) throw new SecurityException("Authentication required.");
        if (facilityId == null) throw new IllegalArgumentException("Facility ID is required.");
        repository.removeFavourite(actor.getId(), facilityId);
    }
}
