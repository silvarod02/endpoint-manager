package br.senac.endpoint;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
class InventoryService {
    private final Employees employees;
    private final Assets assets;

    InventoryService(Employees employees, Assets assets) {
        this.employees = employees;
        this.assets = assets;
    }

    @Transactional(readOnly = true)
    List<Dto.EmployeeView> employees() {
        return employees.findAll(org.springframework.data.domain.Sort.by("name")).stream().map(this::employeeView).toList();
    }

    Dto.EmployeeView saveEmployee(Long id, Dto.EmployeeInput input) {
        Employee employee = id == null ? new Employee() : employee(id);
        employee.name = input.name().strip();
        employee.email = input.email().strip().toLowerCase(Locale.ROOT);
        employee.department = input.department().strip();
        return employeeView(employees.saveAndFlush(employee));
    }

    void deleteEmployee(Long id) {
        employees.delete(employee(id));
        employees.flush();
    }

    @Transactional(readOnly = true)
    List<Dto.AssetView> assets() {
        return assets.findAll(org.springframework.data.domain.Sort.by("tag")).stream().map(this::assetView).toList();
    }

    Dto.AssetView saveAsset(Long id, Dto.AssetInput input) {
        if (input.status() == AssetStatus.EM_USO && input.employeeId() == null
            || input.status() == AssetStatus.DISPONIVEL && input.employeeId() != null
            || input.status() == AssetStatus.BAIXADO && input.employeeId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Ativos em uso exigem um colaborador. Ativos disponíveis ou baixados devem ficar sem vínculo.");
        }
        Asset asset = id == null ? new Asset() : asset(id);
        asset.tag = input.tag().strip().toUpperCase(Locale.ROOT);
        asset.name = input.name().strip();
        asset.category = input.category().strip();
        asset.status = input.status();
        asset.employee = input.employeeId() == null ? null : employee(input.employeeId());
        return assetView(assets.saveAndFlush(asset));
    }

    void deleteAsset(Long id) {
        assets.delete(asset(id));
        assets.flush();
    }

    Asset asset(Long id) {
        return assets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ativo não encontrado."));
    }

    private Employee employee(Long id) {
        return employees.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Colaborador não encontrado."));
    }

    private Dto.EmployeeView employeeView(Employee employee) {
        return new Dto.EmployeeView(employee.id, employee.name, employee.email, employee.department);
    }

    private Dto.AssetView assetView(Asset asset) {
        return new Dto.AssetView(asset.id, asset.tag, asset.name, asset.category, asset.status,
            asset.employee == null ? null : asset.employee.id, asset.employee == null ? null : asset.employee.name);
    }
}
