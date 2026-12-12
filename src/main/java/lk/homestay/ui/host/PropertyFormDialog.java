package lk.homestay.ui.host;

import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.PropertyPhoto;
import lk.homestay.service.PropertyService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PropertyFormDialog extends JDialog {
    private static final int MAX_GUEST_SPINNER = 50;

    private final PropertyService propertyService;
    private final boolean editMode;
    private final int propertyId;

    private final JTextField nameField;
    private final JTextField locationField;
    private final JTextField contactField;
    private final JTextField priceField;
    private final JSpinner maxGuestsSpinner;
    private final JTextArea descriptionArea;

    private final JPanel facilitiesPanel;
    private final Map<Integer, JCheckBox> facilityCheckBoxes = new LinkedHashMap<>();

    private final DefaultListModel<PhotoEntry> photoListModel;
    private final JList<PhotoEntry> photoList;
    private final JTextField photoUrlField;

    private Property existingProperty;
    private boolean saved;

    private static final class PhotoEntry {
        final Integer photoId;
        String path;
        boolean cover;

        PhotoEntry(Integer photoId, String path, boolean cover) {
            this.photoId = photoId;
            this.path = path;
            this.cover = cover;
        }

        @Override
        public String toString() {
            String base = path != null ? path : "";
            return cover ? base + " [Cover]" : base;
        }
    }

    public PropertyFormDialog(Window owner) {
        this(owner, null, false, 0);
    }

    public PropertyFormDialog(Window owner, int propertyId) {
        this(owner, null, true, propertyId);
    }

    public PropertyFormDialog(Window owner, PropertyService propertyService, boolean editMode, int propertyId) {
        super(owner, editMode ? "Edit Property" : "Add Property", ModalityType.APPLICATION_MODAL);
        this.propertyService = propertyService != null ? propertyService : new PropertyService();
        this.editMode = editMode;
        this.propertyId = propertyId;

        setSize(680, 620);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        nameField = new JTextField(26);
        locationField = new JTextField(26);
        contactField = new JTextField(26);
        priceField = new JTextField(16);
        maxGuestsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, MAX_GUEST_SPINNER, 1));
        descriptionArea = new JTextArea(4, 26);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        facilitiesPanel = new JPanel(new GridLayout(0, 2, 8, 4));
        photoListModel = new DefaultListModel<>();
        photoList = new JList<>(photoListModel);
        photoList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        photoList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PhotoEntry entry) {
                    setText(entry.toString());
                }
                return this;
            }
        });
        photoUrlField = new JTextField(22);

        JPanel contentContainer = new JPanel();
        contentContainer.setLayout(new BoxLayout(contentContainer, BoxLayout.Y_AXIS));
        contentContainer.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));

        contentContainer.add(buildFieldsSection());
        contentContainer.add(Box.createVerticalStrut(10));
        contentContainer.add(buildFacilitiesSection());
        contentContainer.add(Box.createVerticalStrut(10));
        contentContainer.add(buildPhotosSection());

        add(new JScrollPane(contentContainer), BorderLayout.CENTER);
        add(buildButtonBar(), BorderLayout.SOUTH);

        loadFacilities();
        if (editMode) {
            loadPropertyForEdit();
        }
    }

    private JPanel buildFieldsSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Property Details"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel("Property name:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(nameField, gbc);

        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel("Location:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(locationField, gbc);

        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel("Contact information:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(contactField, gbc);

        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel("Price per night:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        if (editMode) {
            priceField.setEditable(false);
            JPanel editPricePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            editPricePanel.add(priceField);
            JLabel noteLabel = new JLabel("  Use Change price");
            editPricePanel.add(noteLabel);
            panel.add(editPricePanel, gbc);
        } else {
            panel.add(priceField, gbc);
        }

        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel("Maximum guests:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel spinnerHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        spinnerHolder.add(maxGuestsSpinner);
        panel.add(spinnerHolder, gbc);

        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        panel.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        panel.add(new JScrollPane(descriptionArea), gbc);

        return panel;
    }

    private JPanel buildFacilitiesSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Facilities"));
        panel.add(facilitiesPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildPhotosSection() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Photos"));

        JScrollPane listScroll = new JScrollPane(photoList);
        listScroll.setPreferredSize(new java.awt.Dimension(0, 100));
        panel.add(listScroll, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.add(new JLabel("Path / URL:"));
        controls.add(photoUrlField);

        JButton addUrlButton = new JButton("Add URL/Path");
        addUrlButton.addActionListener(e -> handleAddPhotoFromText());
        controls.add(addUrlButton);

        JButton addPhotoButton = new JButton("Add photo");
        addPhotoButton.addActionListener(e -> handleChoosePhotoFile());
        controls.add(addPhotoButton);

        JButton removePhotoButton = new JButton("Remove photo");
        removePhotoButton.addActionListener(e -> handleRemovePhoto());
        controls.add(removePhotoButton);

        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildButtonBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");

        saveButton.addActionListener(e -> handleSave());
        cancelButton.addActionListener(e -> dispose());

        bar.add(saveButton);
        bar.add(cancelButton);
        return bar;
    }

    private void loadFacilities() {
        facilitiesPanel.removeAll();
        facilityCheckBoxes.clear();
        try {
            List<Facility> allFacilities = propertyService.getAllFacilities();
            if (allFacilities != null) {
                for (Facility facility : allFacilities) {
                    if (facility == null) {
                        continue;
                    }
                    JCheckBox box = new JCheckBox(facility.getFacilityName());
                    facilityCheckBoxes.put(facility.getFacilityId(), box);
                    facilitiesPanel.add(box);
                }
            }
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
        facilitiesPanel.revalidate();
        facilitiesPanel.repaint();
    }

    private void loadPropertyForEdit() {
        try {
            existingProperty = propertyService.getPropertyDetails(propertyId);
            if (existingProperty == null) {
                return;
            }
            nameField.setText(existingProperty.getPropertyName());
            locationField.setText(existingProperty.getLocation());
            contactField.setText(existingProperty.getContactInformation());
            if (existingProperty.getPricePerNight() != null) {
                priceField.setText(existingProperty.getPricePerNight().toPlainString());
            }
            int guests = existingProperty.getMaximumGuests();
            if (guests < 1) {
                guests = 1;
            } else if (guests > MAX_GUEST_SPINNER) {
                guests = MAX_GUEST_SPINNER;
            }
            maxGuestsSpinner.setValue(guests);
            descriptionArea.setText(existingProperty.getDescription());

            if (existingProperty.getFacilities() != null) {
                Set<Integer> selectedIds = new HashSet<>();
                for (Facility f : existingProperty.getFacilities()) {
                    if (f != null) {
                        selectedIds.add(f.getFacilityId());
                    }
                }
                for (Map.Entry<Integer, JCheckBox> entry : facilityCheckBoxes.entrySet()) {
                    entry.getValue().setSelected(selectedIds.contains(entry.getKey()));
                }
            }

            photoListModel.clear();
            if (existingProperty.getPhotos() != null) {
                for (PropertyPhoto photo : existingProperty.getPhotos()) {
                    if (photo != null) {
                        photoListModel.addElement(new PhotoEntry(
                                photo.getPhotoId(),
                                photo.getPhotoUrl(),
                                photo.isCover()
                        ));
                    }
                }
            }
            normalizeCoverFlags();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void handleAddPhotoFromText() {
        String text = photoUrlField.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        addPhotoPath(text.trim());
        photoUrlField.setText("");
    }

    private void handleChoosePhotoFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Photo");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Image Files (JPG, JPEG, PNG, GIF, WEBP)", "jpg", "jpeg", "png", "gif", "webp"));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            if (selected != null) {
                addPhotoPath(selected.getAbsolutePath());
            }
        }
    }

    private void addPhotoPath(String path) {
        boolean makeCover = photoListModel.isEmpty();
        photoListModel.addElement(new PhotoEntry(null, path, makeCover));
        normalizeCoverFlags();
        photoList.repaint();
    }

    private void handleRemovePhoto() {
        int index = photoList.getSelectedIndex();
        if (index < 0) {
            return;
        }
        photoListModel.remove(index);
        normalizeCoverFlags();
        photoList.repaint();
    }

    private void normalizeCoverFlags() {
        for (int i = 0; i < photoListModel.size(); i++) {
            photoListModel.getElementAt(i).cover = (i == 0);
        }
    }

    private List<Integer> getSelectedFacilityIds() {
        List<Integer> ids = new ArrayList<>();
        for (Map.Entry<Integer, JCheckBox> entry : facilityCheckBoxes.entrySet()) {
            if (entry.getValue().isSelected()) {
                ids.add(entry.getKey());
            }
        }
        return ids;
    }

    private List<String> getPhotoPaths() {
        List<String> paths = new ArrayList<>();
        for (int i = 0; i < photoListModel.size(); i++) {
            paths.add(photoListModel.getElementAt(i).path);
        }
        return paths;
    }

    private BigDecimal parsePriceForAdd() {
        String raw = priceField.getText();
        if (raw == null || raw.trim().isEmpty()) {
            UiUtil.showError(this, "Please enter a valid price.");
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            UiUtil.showError(this, "Please enter a valid price.");
            return null;
        }
    }

    private void handleSave() {
        try {
            List<Integer> facilityIds = getSelectedFacilityIds();
            int maxGuests = (Integer) maxGuestsSpinner.getValue();

            if (!editMode) {
                BigDecimal price = parsePriceForAdd();
                if (price == null) {
                    return;
                }

                Property newProperty = new Property();
                newProperty.setPropertyName(nameField.getText().trim());
                newProperty.setLocation(locationField.getText().trim());
                newProperty.setContactInformation(contactField.getText().trim());
                newProperty.setDescription(descriptionArea.getText());
                newProperty.setPricePerNight(price);
                newProperty.setMaximumGuests(maxGuests);

                propertyService.addProperty(newProperty, facilityIds, getPhotoPaths());
            } else {
                Property updated = new Property();
                updated.setPropertyId(propertyId);
                updated.setPropertyName(nameField.getText().trim());
                updated.setLocation(locationField.getText().trim());
                updated.setContactInformation(contactField.getText().trim());
                updated.setDescription(descriptionArea.getText());
                updated.setMaximumGuests(maxGuests);
                if (existingProperty != null) {
                    updated.setHostId(existingProperty.getHostId());
                    updated.setPricePerNight(existingProperty.getPricePerNight());
                    updated.setActiveStatus(existingProperty.getActiveStatus());
                }

                Set<Integer> initialPhotoIds = new HashSet<>();
                if (existingProperty != null && existingProperty.getPhotos() != null) {
                    for (PropertyPhoto p : existingProperty.getPhotos()) {
                        if (p != null && p.getPhotoId() > 0) {
                            initialPhotoIds.add(p.getPhotoId());
                        }
                    }
                }

                Set<Integer> remainingPhotoIds = new HashSet<>();
                List<PhotoEntry> newEntries = new ArrayList<>();
                for (int i = 0; i < photoListModel.size(); i++) {
                    PhotoEntry entry = photoListModel.getElementAt(i);
                    if (entry.photoId != null && entry.photoId > 0) {
                        remainingPhotoIds.add(entry.photoId);
                    } else {
                        newEntries.add(entry);
                    }
                }

                for (Integer oldId : initialPhotoIds) {
                    if (!remainingPhotoIds.contains(oldId)) {
                        propertyService.removePhoto(propertyId, oldId);
                    }
                }

                propertyService.updateProperty(updated, facilityIds);

                for (int i = 0; i < newEntries.size(); i++) {
                    PhotoEntry entry = newEntries.get(i);
                    boolean isCover = (photoListModel.size() == newEntries.size() && i == 0) || entry.cover;
                    propertyService.addPhoto(propertyId, entry.path, isCover);
                }
            }

            saved = true;
            UiUtil.showInfo(this, "Property saved.");
            dispose();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}