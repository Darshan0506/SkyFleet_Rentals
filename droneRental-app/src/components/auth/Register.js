import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { Formik, Form, Field, ErrorMessage } from "formik";
import * as Yup from "yup";
import "react-phone-input-2/lib/bootstrap.css";
import PhoneInput from "react-phone-input-2"; // <-- Importing PhoneInput component

const Register = () => {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [isLoading, setIsLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);

  const initialValues = {
    name: "",
    email: "",
    phone: "", // <-- stores value from react-phone-input-2 (e.g. "+919876543210")
    address: "",
    password: "",
    confirmPassword: "",
    acceptTerms: false,
  };

  // Updated phone validation for E.164 international format, including country code.
  const validationSchema = Yup.object({
    name: Yup.string()
      .min(2, "Name must be at least 2 characters")
      .max(100, "Name must be at most 100 characters")
      .matches(
        /^[A-Za-z\s.']+$/,
        "Name can only contain letters, spaces, and periods"
      )
      .required("Name is required"),
    email: Yup.string()
      .email("Enter a valid email address")
      .required("Email is required")
      .matches(/^\S+@\S+\.\S+$/, "Email cannot have whitespace"),
    phone: Yup.string()
      .matches(
        /^\+?[1-9]\d{9,14}$/, // Accepts + and 10-15 digits (E.164), matching PhoneInput format
        "Enter a valid phone number with country code"
      )
      .required("Phone number is required"),
    address: Yup.string()
      .min(10, "Address must be at least 10 characters")
      .max(500, "Address must be at most 500 characters")
      .required("Address is required"),
    password: Yup.string()
      .min(8, "Password must be at least 8 characters long")
      .matches(/[a-z]/, "Password must contain at least one lowercase letter")
      .matches(/[A-Z]/, "Password must contain at least one uppercase letter")
      .matches(/\d/, "Password must contain at least one number")
      .matches(
        /[@$!%*?&]/,
        "Password must contain at least one special character (@$!%*?&)"
      )
      .required("Password is required"),
    confirmPassword: Yup.string()
      .oneOf([Yup.ref("password"), null], "Passwords must match")
      .required("Confirm your password"),
    acceptTerms: Yup.boolean().oneOf([true], "You must accept the terms"),
  });

  const handleSubmit = async (values, { setSubmitting, setFieldError }) => {
    setIsLoading(true);
    try {
      const userData = {
        name: values.name.trim(),
        email: values.email.trim(),
        phone: `+${values.phone.trim().replace(/^(\+)?/, "")}`, // ensures leading +
        address: values.address.trim(),
        password: values.password,
        acceptTerms: values.acceptTerms,
      };
      const success = await register(userData);
      if (success) navigate("/");
    } catch (error) {
      if (error.response?.data?.errors) {
        error.response.data.errors.forEach((err) => {
          setFieldError(err.field, err.message);
        });
      }
    } finally {
      setIsLoading(false);
      setSubmitting(false);
    }
  };

  return (
    <div
      className="register-page py-5"
      style={{ backgroundColor: "#f5f5f5", minHeight: "100vh" }}
    >
      <div className="container">
        <div className="row">
          {/* Left Panel – unchanged */}
          <div className="col-md-4">
            <div
              className="p-4 text-white rounded shadow position-sticky"
              style={{
                backgroundColor: "#e76f51",
                top: "100px",
                minHeight: "500px",
              }}
            >
              <h2 className="fw-bold mb-3">Welcome to SkyFleet Rentals</h2>
              <p>
                Join us today by creating an account and elevate your aerial
                experience.
              </p>
              <ul className="list-unstyled fs-6 mt-4">
                <li className="mb-2">
                  <i className="fas fa-check-circle me-2"></i>50+ drones ready
                </li>
                <li className="mb-2">
                  <i className="fas fa-check-circle me-2"></i>Flexible rental
                  plans
                </li>
                <li className="mb-2">
                  <i className="fas fa-check-circle me-2"></i>Trusted safety &
                  support
                </li>
              </ul>
              <div className="text-center mt-4">
                <img
                  src="/assets/img/blackdrone.png"
                  alt="Drone"
                  className="img-fluid"
                  style={{ maxHeight: "310px" }}
                />
              </div>
            </div>
          </div>

          {/* Right Form */}
          <div className="col-md-8">
            <div className="card card-custom shadow p-4 bg-white">
              <div
                className="card-header text-center text-white"
                style={{ backgroundColor: "#e76f51" }}
              >
                <h3 className="mb-0">Create Account</h3>
                <p className="mb-0 mt-2">
                  Join SkyFleet Rentals and start your drone adventure
                </p>
              </div>
              <div className="card-body p-4">
                <Formik
                  initialValues={initialValues}
                  validationSchema={validationSchema}
                  onSubmit={handleSubmit}
                >
                  {({
                    isSubmitting,
                    errors,
                    touched,
                    values,
                    setFieldValue,
                  }) => (
                    <Form>
                      {/* Full Name */}
                      <div className="mb-3">
                        <label className="form-label fw-bold">
                          <i className="fas fa-user me-2"></i>Full Name
                        </label>
                        <Field
                          type="text"
                          name="name"
                          className={`form-control ${
                            errors.name && touched.name ? "is-invalid" : ""
                          }`}
                        />
                        <ErrorMessage
                          name="name"
                          component="div"
                          className="invalid-feedback"
                        />
                      </div>

                      {/* Email */}
                      <div className="mb-3">
                        <label className="form-label fw-bold">
                          <i className="fas fa-envelope me-2"></i>Email
                        </label>
                        <Field
                          type="email"
                          name="email"
                          className={`form-control ${
                            errors.email && touched.email ? "is-invalid" : ""
                          }`}
                          autoComplete="off"
                        />
                        <ErrorMessage
                          name="email"
                          component="div"
                          className="invalid-feedback"
                        />
                      </div>

                      {/* Phone (with automatic country code and formatting) */}
                      <div className="mb-3">
                        <label className="form-label fw-bold">
                          <i className="fas fa-phone me-2"></i>Phone
                        </label>
                        <PhoneInput
                          country={"in"} // Default to India, change as needed
                          value={values.phone}
                          onChange={(phone) => setFieldValue("phone", phone)}
                          inputProps={{
                            name: "phone",
                            required: true,
                            className:
                              errors.phone && touched.phone
                                ? "is-invalid form-control"
                                : "form-control",
                          }}
                          enableSearch={true}
                          containerClass="w-100"
                          inputClass="w-100"
                          buttonClass=""
                          dropdownClass=""
                        />
                        <ErrorMessage
                          name="phone"
                          component="div"
                          className="invalid-feedback"
                        />
                        <small className="text-muted">
                          Select your country and enter your phone number
                        </small>
                      </div>

                      {/* Address */}
                      <div className="mb-3">
                        <label className="form-label fw-bold">
                          <i className="fas fa-map-marker-alt me-2"></i>Address
                        </label>
                        <Field
                          as="textarea"
                          name="address"
                          rows="2"
                          className={`form-control ${
                            errors.address && touched.address
                              ? "is-invalid"
                              : ""
                          }`}
                        />
                        <ErrorMessage
                          name="address"
                          component="div"
                          className="invalid-feedback"
                        />
                      </div>

                      {/* Password and Confirm Password */}
                      <div className="row mb-3">
                        <div className="col-md-6">
                          <label className="form-label fw-bold">
                            <i className="fas fa-lock me-2"></i>Password
                          </label>
                          <div className="input-group">
                            <Field
                              type={showPassword ? "text" : "password"}
                              name="password"
                              className={`form-control ${
                                errors.password && touched.password
                                  ? "is-invalid"
                                  : ""
                              }`}
                            />
                            <button
                              type="button"
                              className="btn btn-outline-secondary"
                              onClick={() => setShowPassword(!showPassword)}
                            >
                              <i
                                className={`fas ${
                                  showPassword ? "fa-eye-slash" : "fa-eye"
                                }`}
                              ></i>
                            </button>
                          </div>
                          <ErrorMessage
                            name="password"
                            component="div"
                            className="invalid-feedback"
                          />
                        </div>
                        <div className="col-md-6">
                          <label className="form-label fw-bold">
                            <i className="fas fa-lock me-2"></i>Confirm Password
                          </label>
                          <div className="input-group">
                            <Field
                              type={showConfirmPassword ? "text" : "password"}
                              name="confirmPassword"
                              className={`form-control ${
                                errors.confirmPassword &&
                                touched.confirmPassword
                                  ? "is-invalid"
                                  : ""
                              }`}
                            />
                            <button
                              type="button"
                              className="btn btn-outline-secondary"
                              onClick={() =>
                                setShowConfirmPassword(!showConfirmPassword)
                              }
                            >
                              <i
                                className={`fas ${
                                  showConfirmPassword
                                    ? "fa-eye-slash"
                                    : "fa-eye"
                                }`}
                              ></i>
                            </button>
                          </div>
                          <ErrorMessage
                            name="confirmPassword"
                            component="div"
                            className="invalid-feedback"
                          />
                        </div>
                      </div>
                      <div className="mb-3">
                        <small className="text-muted">
                          <strong>Password requirements:</strong>
                          <ul className="mb-0 mt-1">
                            <li>At least 8 characters</li>
                            <li>1 uppercase, 1 lowercase, 1 number</li>
                            <li>1 special character (@$!%*?&amp;)</li>
                          </ul>
                        </small>
                      </div>

                      {/* Accept Terms */}
                      <div className="mb-3 form-check">
                        <Field
                          type="checkbox"
                          name="acceptTerms"
                          className={`form-check-input ${
                            errors.acceptTerms && touched.acceptTerms
                              ? "is-invalid"
                              : ""
                          }`}
                        />
                        <label className="form-check-label">
                          I agree to the{" "}
                          <Link to="/term">Terms & Conditions</Link>
                        </label>
                        <ErrorMessage
                          name="acceptTerms"
                          component="div"
                          className="invalid-feedback"
                        />
                      </div>
                      <div className="d-grid mb-3">
                        <button
                          type="submit"
                          className="btn btn-orange btn-lg"
                          disabled={isSubmitting || isLoading}
                        >
                          {isLoading ? (
                            <>
                              <span className="spinner-border spinner-border-sm me-2"></span>
                              Creating Account...
                            </>
                          ) : (
                            <>
                              <i className="fas fa-user-plus me-2"></i>Create
                              Account
                            </>
                          )}
                        </button>
                      </div>
                      <div className="text-center text-muted mb-3">or</div>

                      {/* Google signup */}
                      <div className="d-grid gap-2 mb-3">
                        <button
                          type="button"
                          className="btn btn-outline-dark"
                          onClick={() =>
                            (window.location.href =
                              "http://localhost:8080/oauth2/authorization/google")
                          }
                        >
                          <i className="fab fa-google me-2"></i>
                          Sign up with Google
                        </button>
                      </div>
                      <div className="text-center">
                        <p className="mb-0">
                          Already have an account?{" "}
                          <Link
                            to="/login"
                            className="fw-bold"
                            style={{ color: "#e76f51" }}
                          >
                            Sign in here
                          </Link>
                        </p>
                      </div>
                    </Form>
                  )}
                </Formik>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Register;
