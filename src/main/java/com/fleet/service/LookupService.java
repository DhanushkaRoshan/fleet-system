package com.fleet.service;

import com.fleet.domain.Brand;
import com.fleet.domain.Category;
import com.fleet.domain.RecordStatus;
import com.fleet.dto.LookupForm;
import com.fleet.repository.BrandRepository;
import com.fleet.repository.CategoryRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD for the two small reference tables shared by vehicles and accessories. */
@Service
@Transactional(readOnly = true)
public class LookupService {

    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final ActivityLogService activity;

    public LookupService(CategoryRepository categories, BrandRepository brands, ActivityLogService activity) {
        this.categories = categories;
        this.brands = brands;
        this.activity = activity;
    }

    public List<Category> activeCategories() {
        return categories.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    public List<Brand> activeBrands() {
        return brands.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    public List<Category> allCategories() {
        return categories.findAll(org.springframework.data.domain.Sort.by("name"));
    }

    public List<Brand> allBrands() {
        return brands.findAll(org.springframework.data.domain.Sort.by("name"));
    }

    public Category category(Long id) {
        return categories.findById(id).orElseThrow(() -> new NotFoundException("Category", id));
    }

    public Brand brand(Long id) {
        return brands.findById(id).orElseThrow(() -> new NotFoundException("Brand", id));
    }

    @Transactional
    public Category saveCategory(LookupForm form) {
        boolean clash = form.isNew()
                ? categories.existsByNameIgnoreCase(form.getName())
                : categories.existsByNameIgnoreCaseAndIdNot(form.getName(), form.getId());
        if (clash) {
            throw new BusinessRuleException("name", "A category called \"" + form.getName() + "\" already exists");
        }
        Category category = form.isNew() ? new Category() : category(form.getId());
        category.setName(form.getName().trim());
        category.setDescription(form.getDescription());
        category.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);
        Category saved = categories.save(category);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Category", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public Brand saveBrand(LookupForm form) {
        boolean clash = form.isNew()
                ? brands.existsByNameIgnoreCase(form.getName())
                : brands.existsByNameIgnoreCaseAndIdNot(form.getName(), form.getId());
        if (clash) {
            throw new BusinessRuleException("name", "A brand called \"" + form.getName() + "\" already exists");
        }
        Brand brand = form.isNew() ? new Brand() : brand(form.getId());
        brand.setName(form.getName().trim());
        brand.setDescription(form.getDescription());
        brand.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);
        Brand saved = brands.save(brand);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Brand", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = category(id);
        category.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Category", id, category.getName());
    }

    @Transactional
    public void deleteBrand(Long id) {
        Brand brand = brand(id);
        brand.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Brand", id, brand.getName());
    }

    public LookupForm categoryForm(Long id) {
        Category c = category(id);
        LookupForm f = new LookupForm();
        f.setId(c.getId());
        f.setName(c.getName());
        f.setDescription(c.getDescription());
        f.setActive(c.getStatus() == RecordStatus.ACTIVE);
        return f;
    }

    public LookupForm brandForm(Long id) {
        Brand b = brand(id);
        LookupForm f = new LookupForm();
        f.setId(b.getId());
        f.setName(b.getName());
        f.setDescription(b.getDescription());
        f.setActive(b.getStatus() == RecordStatus.ACTIVE);
        return f;
    }
}
