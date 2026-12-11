package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.SpeciesDominanceResponseDto;
import cl.ufro.isoft.rickmorty.service.SpeciesDominanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SpeciesDominanceController {

    private final SpeciesDominanceService speciesDominanceService;

    public SpeciesDominanceController(SpeciesDominanceService speciesDominanceService) {
        this.speciesDominanceService = speciesDominanceService;
    }

    @GetMapping("/characters/species-dominance/{species}")
    public SpeciesDominanceResponseDto getSpeciesDominance(@PathVariable("species") String species) {
        return speciesDominanceService.calcularDominancia(species);
    }
}
