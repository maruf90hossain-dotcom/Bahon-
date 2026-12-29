const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_123";
const DRIVER_UID = "driver_456";
const OTHER_UID = "other_789";
const ADMIN_UID = "admin_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot access any nationwide collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("profiles").doc(CUSTOMER_UID).get());
  await assertFails(db.collection("locations").where("active", "==", true).get());
  await assertFails(db.collection("drivers").where("available", "==", true).get());
  await assertFails(db.collection("bookings").where("status", "==", "open").get());
  await assertFails(db.collection("booking_offers").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(db.collection("transactions").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(db.collection("notifications").where("recipientId", "==", DRIVER_UID).get());
});

test("locations: dynamic nationwide location database is readable by signed-in users and writable only by admins", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext(OTHER_UID, { email: "maruf90hossain@gmail.com", email_verified: false })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "maruf90hossain@gmail.com", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Customer and unverified spoofed email CANNOT create locations
  await assertFails(
    customerDb.collection("locations").doc("loc_1").set({
      level: "upazila",
      nameEn: "Sreemangal",
      nameBn: "শ্রীমঙ্গল",
      parentId: "dist_moulvibazar",
      divisionName: "Sylhet",
      districtName: "Moulvibazar",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    spoofedAdminDb.collection("locations").doc("loc_1").set({
      level: "upazila",
      nameEn: "Spoof",
      nameBn: "স্পুফ",
      parentId: "dist_dhaka",
      divisionName: "Dhaka",
      districtName: "Dhaka",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Verified admin creates dynamic location
  await assertSucceeds(
    verifiedAdminDb.collection("locations").doc("loc_sreemangal").set({
      level: "upazila",
      nameEn: "Sreemangal",
      nameBn: "শ্রীমঙ্গল",
      parentId: "dist_moulvibazar",
      divisionName: "Sylhet",
      districtName: "Moulvibazar",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in customer queries active locations
  await assertSucceeds(
    customerDb.collection("locations").where("active", "==", true).get()
  );
});

test("nationwide drivers & cross-district bookings with room rental & notifications work securely", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = pastDate(10000);

  // Driver registers with nationwide service enabled
  await assertSucceeds(
    driverDb.collection("drivers").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      displayName: "Hasanuzzaman",
      vehicleLabel: "Pickup 1.5 Ton",
      truckNumber: "Chatto Metro-Na 12-8899",
      vehicleType: "pickup",
      serviceCategory: "both",
      baseArea: "Agrabad",
      serviceDivision: "Chattogram",
      serviceDistrict: "Chattogram",
      serviceAreas: ["Chattogram", "Cox's Bazar", "Cumilla"],
      nationwideService: true,
      capacityKg: 1500,
      rating: 4.9,
      completedTrips: 0,
      available: true,
      baseFareBdt: 2200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer from Dhaka creates cross-district ROOM rental booking in Cox's Bazar
  await assertSucceeds(
    customerDb.collection("bookings").doc("book_room_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Farhana Islam",
      serviceCategory: "room",
      pickupDivision: "Chattogram",
      pickupDistrict: "Cox's Bazar",
      pickupUpazila: "Cox's Bazar Sadar",
      pickupUnion: "Ward 1",
      pickupArea: "Kolatoli Beach",
      pickupDetail: "Near Marine Drive",
      dropDivision: "Chattogram",
      dropDistrict: "Cox's Bazar",
      dropArea: "Kolatoli Beach",
      dropDetail: "Check-in 2 PM",
      vehicleType: "van",
      roomType: "family_flat",
      guestCount: 4,
      nightsCount: 2,
      cargoDescription: "Family room for 2 nights near beach",
      weightKg: 1,
      budgetBdt: 4500,
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer dispatches booking notification to matching available driver
  await assertSucceeds(
    customerDb.collection("notifications").doc("notif_1").set({
      recipientId: DRIVER_UID,
      senderId: CUSTOMER_UID,
      bookingId: "book_room_1",
      titleEn: "New room booking in Cox's Bazar",
      titleBn: "কক্সবাজার-এ নতুন রুম বুকিং",
      bodyEn: "Budget ৳4500 · 4 guests · 2 nights",
      bodyBn: "বাজেট ৳4500 · ৪ জন · ২ রাত",
      serviceCategory: "room",
      districtName: "Cox's Bazar",
      read: false,
      createdAt: ts,
    })
  );

  // Outsider CANNOT read driver's notification
  await assertFails(otherDb.collection("notifications").doc("notif_1").get());
  // Driver queries own notifications and marks read
  await assertSucceeds(
    driverDb.collection("notifications").where("recipientId", "==", DRIVER_UID).get()
  );
  await assertSucceeds(
    driverDb.collection("notifications").doc("notif_1").update({ read: true })
  );
});

test("transactions: advance, remaining balance, driver payout & admin-only verification", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "maruf90hossain@gmail.com", email_verified: true })
    .firestore();
  const ts = pastDate(10000);

  // Create open booking (Sylhet -> Rajshahi cross-division!)
  await assertSucceeds(
    customerDb.collection("bookings").doc("book_nat_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Sadia Enterprise",
      serviceCategory: "vehicle",
      pickupDivision: "Sylhet",
      pickupDistrict: "Sylhet",
      pickupArea: "Sylhet Sadar",
      pickupDetail: "Zindabazar",
      dropDivision: "Rajshahi",
      dropDistrict: "Bogura",
      dropArea: "Bogura Sadar",
      dropDetail: "Satmatha",
      vehicleType: "mini_truck",
      cargoDescription: "Wholesale garments",
      weightKg: 1800,
      budgetBdt: 9500,
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Driver submits offer
  await assertSucceeds(
    driverDb.collection("booking_offers").doc("offer_nat_1").set({
      bookingId: "book_nat_1",
      customerId: CUSTOMER_UID,
      driverId: DRIVER_UID,
      driverName: "Kamal Uddin",
      vehicleLabel: "Mini-Truck 3T",
      offerAmountBdt: 9000,
      etaMinutes: 45,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer accepts offer + creates advance pending transaction atomically
  const batch = customerDb.batch();
  const now = pastDate(1000);
  batch.update(customerDb.collection("bookings").doc("book_nat_1"), {
    status: "assigned",
    assignedDriverId: DRIVER_UID,
    assignedDriverName: "Kamal Uddin",
    agreedFareBdt: 9000,
    updatedAt: now,
  });
  batch.update(customerDb.collection("booking_offers").doc("offer_nat_1"), {
    status: "accepted",
    updatedAt: now,
  });
  batch.set(customerDb.collection("transactions").doc("tx_adv_1"), {
    bookingId: "book_nat_1",
    customerId: CUSTOMER_UID,
    driverId: DRIVER_UID,
    amountBdt: 3000,
    paymentStage: "advance",
    paymentMethod: "bkash_reference",
    referenceCode: "BKH778899",
    status: "paid",
    verified: false,
    routeSummary: "Sylhet → Bogura",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Customer CANNOT self-verify payment!
  await assertFails(
    customerDb.collection("transactions").doc("tx_adv_1").update({
      verified: true,
      updatedAt: pastDate(500),
    })
  );

  // Driver CANNOT self-verify payment!
  await assertFails(
    driverDb.collection("transactions").doc("tx_adv_1").update({
      verified: true,
      updatedAt: pastDate(500),
    })
  );

  // Verified Admin CAN verify payment!
  await assertSucceeds(
    adminDb.collection("transactions").doc("tx_adv_1").update({
      verified: true,
      verifiedBy: ADMIN_UID,
      verifiedAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  // Delete strictly prohibited on financial ledger
  await assertFails(adminDb.collection("transactions").doc("tx_adv_1").delete());
});
